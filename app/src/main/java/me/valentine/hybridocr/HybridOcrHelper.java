package me.valentine.hybridocr;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.Rect;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HybridOcrHelper {

    public interface RecognitionListener {
        void onWordRecognized(String word);
        void onComplete(String fullText, long latencyMs, String mode);
        void onError(String message);
    }

    private final Interpreter classifierInterpreter;
    private final Interpreter printedCrnnInterpreter;
    private final Interpreter handwrittenCrnnInterpreter;
    private final Map<Integer, String> vocab;
    private final LatencyTracker latencyTracker = new LatencyTracker();

    public HybridOcrHelper(Context context) throws IOException {
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(Math.max(2, Runtime.getRuntime().availableProcessors() / 2));
        options.setAllowFp16PrecisionForFp32(true);

        classifierInterpreter = new Interpreter(loadModel(context, "segmentation_model_fp16.tflite"), options);
        printedCrnnInterpreter = new Interpreter(loadModel(context, "printed_int8.tflite"), options);
        handwrittenCrnnInterpreter = new Interpreter(loadModel(context, "hw_fp16.tflite"), options);
        vocab = loadVocab(context);

        int classifierOut = classifierInterpreter.getOutputTensor(0).shape()[1];
        if (classifierOut != 1) {
            throw new IOException("Classifier output shape mismatch: expected [1,1]");
        }

        int[] printedOutShape = printedCrnnInterpreter.getOutputTensor(0).shape();
        if (printedOutShape.length != 3 || printedOutShape[1] != 32 || printedOutShape[2] != 81) {
            throw new IOException("Printed CRNN output shape mismatch: expected [1,32,81]");
        }

        int[] handwrittenOutShape = handwrittenCrnnInterpreter.getOutputTensor(0).shape();
        if (handwrittenOutShape.length != 3 || handwrittenOutShape[1] != 32 || handwrittenOutShape[2] != 81) {
            throw new IOException("Handwritten CRNN output shape mismatch: expected [1,32,81]");
        }
    }

    private MappedByteBuffer loadModel(Context context, String assetName) throws IOException {
        try (AssetFileDescriptor afd = context.getAssets().openFd(assetName);
             FileInputStream fis = afd.createInputStream();
             FileChannel channel = fis.getChannel()) {
            return channel.map(FileChannel.MapMode.READ_ONLY, afd.getStartOffset(), afd.getDeclaredLength());
        }
    }

    private Map<Integer, String> loadVocab(Context context) throws IOException {
        try (InputStreamReader reader = new InputStreamReader(context.getAssets().open("vocab.json"))) {
            com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
            com.google.gson.JsonArray arr = obj.getAsJsonArray("sorted_vocab");
            Map<Integer, String> map = new HashMap<>();
            for (int i = 0; i < arr.size(); i++) {
                map.put(i, arr.get(i).getAsString());
            }
            return map;
        } catch (Exception e) {
            throw new IOException("Failed to load vocab.json: " + e.getMessage(), e);
        }
    }

    public OcrResult processImage(Bitmap bitmap) throws Exception {
        return processImage(bitmap, null);
    }

    public OcrResult processImage(Bitmap bitmap, RecognitionListener listener) throws Exception {
        latencyTracker.reset();
        latencyTracker.start("total");

        try {
            List<Rect> wordBoxes = ImagePreprocessor.detectWordBoxes(bitmap);
            if (wordBoxes.isEmpty()) {
                wordBoxes.add(new Rect(0, 0, bitmap.getWidth(), bitmap.getHeight()));
            }

            List<List<Rect>> lines = LayoutBuilder.groupIntoLines(wordBoxes);
            List<String> outputLines = new ArrayList<>();
            int printedCount = 0;
            int handwrittenCount = 0;
            int recognizedWords = 0;

            for (List<Rect> line : lines) {
                List<Rect> sortedLine = LayoutBuilder.sortByLeft(line);
                List<String> words = new ArrayList<>();

                for (Rect box : sortedLine) {
                    Bitmap crop = ImagePreprocessor.safeCrop(bitmap, box);
                    if (crop == null) {
                        continue;
                    }

                    try {
                        float[][][][] classifierInput = ImagePreprocessor.preprocessForClassifier(crop);
                        float[][] classifierOutput = new float[1][1];
                        classifierInterpreter.run(classifierInput, classifierOutput);
                        boolean handwritten = classifierOutput[0][0] > 0.5f;

                        if (handwritten) {
                            handwrittenCount++;
                        } else {
                            printedCount++;
                        }

                        float[][][][] crnnInput = ImagePreprocessor.preprocessForCrnn(crop);
                        float[][][] crnnOutput = new float[1][32][81];

                        if (handwritten) {
                            handwrittenCrnnInterpreter.run(crnnInput, crnnOutput);
                        } else {
                            printedCrnnInterpreter.run(crnnInput, crnnOutput);
                        }

                        String word = CtcDecoder.greedyDecode(crnnOutput[0], vocab);
                        words.add(word);
                        recognizedWords++;

                        if (listener != null) {
                            listener.onWordRecognized(word);
                        }
                    } finally {
                        crop.recycle();
                    }
                }

                if (!words.isEmpty()) {
                    outputLines.add(String.join(" ", words));
                }
            }

            latencyTracker.stop("total");
            long totalMs = latencyTracker.getLatency("total") / 1_000_000L;
            String mode = handwrittenCount > printedCount ? "handwritten" : "printed";
            String fullText = String.join("\n", outputLines);
            OcrResult result = new OcrResult(fullText, mode, recognizedWords == 0 ? 0f : 1f, latencyTracker.getAllLatencies());

            if (listener != null) {
                listener.onComplete(fullText, totalMs, mode);
            }
            return result;
        } catch (Exception e) {
            latencyTracker.stop("total");
            if (listener != null) {
                listener.onError(e.getMessage() == null ? "OCR failed" : e.getMessage());
            }
            throw e;
        }
    }

    public void close() {
        classifierInterpreter.close();
        printedCrnnInterpreter.close();
        handwrittenCrnnInterpreter.close();
    }

    public static class OcrResult {
        private final String text;
        private final String mode;
        private final float confidence;
        private final Map<String, Long> timings;

        public OcrResult(String text, String mode, float confidence, Map<String, Long> timings) {
            this.text = text;
            this.mode = mode;
            this.confidence = confidence;
            this.timings = timings;
        }

        public String getText() {
            return text;
        }

        public String getMode() {
            return mode;
        }

        public float getConfidence() {
            return confidence;
        }

        public Map<String, Long> getTimings() {
            return timings;
        }

        public long getLatencyMs() {
            Long ns = timings.get("total");
            return ns == null ? 0L : ns / 1_000_000L;
        }
    }
}
