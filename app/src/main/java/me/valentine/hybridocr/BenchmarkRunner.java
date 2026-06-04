package me.valentine.hybridocr;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class BenchmarkRunner implements AutoCloseable {
    private final Context context;
    private final HybridOcrHelper ocrHelper;

    public BenchmarkRunner(Context context) throws IOException {
        this.context = context.getApplicationContext();
        this.ocrHelper = new HybridOcrHelper(this.context);
    }

    public String run() throws Exception {
        String[] assets = context.getAssets().list("benchmark");
        if (assets == null || assets.length == 0) {
            return "No benchmark assets found.";
        }

        List<BenchmarkSample> samples = new ArrayList<>();
        int skippedSamples = 0;
        for (String asset : assets) {
            if (asset.endsWith(".png") || asset.endsWith(".jpg")) {
                String baseName = asset.substring(0, asset.lastIndexOf('.'));
                String labelFile = baseName + ".txt";
                try {
                    Bitmap bitmap = loadBitmapFromAssets("benchmark/" + asset);
                    String groundTruth = loadTextFromAssets("benchmark/" + labelFile);
                    long startTime = System.nanoTime();
                    HybridOcrHelper.OcrResult result = ocrHelper.processImage(bitmap);
                    long timeMs = (System.nanoTime() - startTime) / 1_000_000;
                    samples.add(new BenchmarkSample(groundTruth, result.getText(), timeMs));
                    bitmap.recycle();
                } catch (Exception e) {
                    skippedSamples++;
                }
            }
        }

        return buildReport(samples, skippedSamples);
    }

    private String buildReport(List<BenchmarkSample> samples, int skippedSamples) {
        StringBuilder report = new StringBuilder();
        report.append("Device: ").append(Build.MODEL).append("\n");
        report.append("Android: ").append(Build.VERSION.RELEASE).append("\n");
        report.append("Skipped samples: ").append(skippedSamples).append("\n\n");

        double totalCer = 0;
        double totalWer = 0;
        long totalTime = 0;
        int count = samples.size();
        for (int i = 0; i < count; i++) {
            BenchmarkSample sample = samples.get(i);
            double cer = Levenshtein.cer(sample.getPredicted(), sample.getGroundTruth());
            double wer = Levenshtein.wer(sample.getPredicted(), sample.getGroundTruth());
            totalCer += cer;
            totalWer += wer;
            totalTime += sample.getTimeMs();
            report.append(String.format("Sample %d:\n", i + 1));
            report.append("  GT: ").append(sample.getGroundTruth()).append("\n");
            report.append("  Pred: ").append(sample.getPredicted()).append("\n");
            report.append(String.format("  CER: %.2f%%\n", cer * 100));
            report.append(String.format("  WER: %.2f%%\n", wer * 100));
            report.append("  Time: ").append(sample.getTimeMs()).append(" ms\n\n");
        }

        if (count > 0) {
            report.append(String.format("Average CER: %.2f%%\n", (totalCer / count) * 100));
            report.append(String.format("Average WER: %.2f%%\n", (totalWer / count) * 100));
            report.append("Average Time: ").append(totalTime / count).append(" ms\n");
        }
        return report.toString();
    }

    private Bitmap loadBitmapFromAssets(String path) throws IOException {
        try (InputStream is = context.getAssets().open(path)) {
            return BitmapFactory.decodeStream(is);
        }
    }

    private String loadTextFromAssets(String path) throws IOException {
        try (InputStream is = context.getAssets().open(path);
             java.util.Scanner scanner = new java.util.Scanner(is).useDelimiter("\\A")) {
            return scanner.hasNext() ? scanner.next() : "";
        }
    }

    @Override
    public void close() {
        ocrHelper.close();
    }
}
