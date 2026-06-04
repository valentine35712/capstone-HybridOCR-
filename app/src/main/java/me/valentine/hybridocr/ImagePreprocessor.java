package me.valentine.hybridocr;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;

import java.util.ArrayList;
import java.util.List;

public class ImagePreprocessor {

    private static final int CLASSIFIER_SIZE = 224;
    private static final int CRNN_HEIGHT = 32;
    private static final int CRNN_WIDTH = 128;
    private static final int MIN_WORD_WIDTH = 6;
    private static final int MIN_WORD_HEIGHT = 6;

    private ImagePreprocessor() {
    }

    public static Bitmap safeCrop(Bitmap bitmap, Rect cropRect) {
        int left = Math.max(0, cropRect.left);
        int top = Math.max(0, cropRect.top);
        int right = Math.min(bitmap.getWidth(), cropRect.right);
        int bottom = Math.min(bitmap.getHeight(), cropRect.bottom);
        if (right <= left || bottom <= top) {
            return null;
        }
        return Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top);
    }

    public static List<Rect> detectWordBoxes(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        int[] gray = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            gray[i] = clampToByte(Math.round(0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)));
        }

        int threshold = otsuThreshold(gray);
        boolean[] ink = new boolean[gray.length];
        for (int i = 0; i < gray.length; i++) {
            ink[i] = gray[i] < threshold;
        }

        List<Rect> lines = findLineBounds(ink, width, height);
        List<Rect> wordBoxes = new ArrayList<>();
        for (Rect line : lines) {
            wordBoxes.addAll(findWordBounds(ink, width, height, line));
        }
        return wordBoxes;
    }

    public static float[][][][] preprocessForClassifier(Bitmap crop) {
        Bitmap resized = Bitmap.createScaledBitmap(crop, CLASSIFIER_SIZE, CLASSIFIER_SIZE, true);
        int[] pixels = new int[CLASSIFIER_SIZE * CLASSIFIER_SIZE];
        resized.getPixels(pixels, 0, CLASSIFIER_SIZE, 0, 0, CLASSIFIER_SIZE, CLASSIFIER_SIZE);

        float[][][][] input = new float[1][CLASSIFIER_SIZE][CLASSIFIER_SIZE][3];
        int idx = 0;
        for (int y = 0; y < CLASSIFIER_SIZE; y++) {
            for (int x = 0; x < CLASSIFIER_SIZE; x++) {
                int p = pixels[idx++];
                input[0][y][x][0] = Color.red(p) / 255.0f;
                input[0][y][x][1] = Color.green(p) / 255.0f;
                input[0][y][x][2] = Color.blue(p) / 255.0f;
            }
        }
        if (resized != crop) resized.recycle();
        return input;
    }

    public static float[][][][] preprocessForCrnn(Bitmap crop) {
        int width = crop.getWidth();
        int height = crop.getHeight();
        int[] pixels = new int[width * height];
        crop.getPixels(pixels, 0, width, 0, 0, width, height);

        int[] gray = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            int g = clampToByte(Math.round(0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)));
            gray[i] = g;
        }

        int threshold = otsuThreshold(gray);
        Bitmap binary = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int[] bwPixels = new int[pixels.length];
        for (int i = 0; i < gray.length; i++) {
            int value = gray[i] < threshold ? 0 : 255;
            bwPixels[i] = Color.argb(255, value, value, value);
        }
        binary.setPixels(bwPixels, 0, width, 0, 0, width, height);

        float scale = (float) CRNN_HEIGHT / (float) height;
        int scaledWidth = Math.max(1, Math.round(width * scale));
        Bitmap scaled;
        if (scaledWidth > CRNN_WIDTH) {
            scaled = Bitmap.createScaledBitmap(binary, CRNN_WIDTH, CRNN_HEIGHT, true);
        } else {
            scaled = Bitmap.createScaledBitmap(binary, scaledWidth, CRNN_HEIGHT, true);
        }

        float[][][][] input = new float[1][CRNN_HEIGHT][CRNN_WIDTH][1];
        for (int y = 0; y < CRNN_HEIGHT; y++) {
            for (int x = 0; x < CRNN_WIDTH; x++) {
                float v = 1.0f;
                if (x < scaled.getWidth()) {
                    int p = scaled.getPixel(x, y);
                    v = Color.red(p) / 255.0f;
                }
                input[0][y][x][0] = v;
            }
        }

        if (scaled != binary) scaled.recycle();
        binary.recycle();
        return input;
    }

    private static List<Rect> findLineBounds(boolean[] ink, int width, int height) {
        List<Rect> lines = new ArrayList<>();
        int minInkPerRow = Math.max(1, width / 200);
        int gapTolerance = Math.max(1, height / 200);
        int start = -1;
        int lastInk = -1;
        int emptyRows = 0;

        for (int y = 0; y < height; y++) {
            int rowInk = 0;
            int offset = y * width;
            for (int x = 0; x < width; x++) {
                if (ink[offset + x]) {
                    rowInk++;
                }
            }

            if (rowInk >= minInkPerRow) {
                if (start < 0) {
                    start = y;
                }
                lastInk = y;
                emptyRows = 0;
            } else if (start >= 0 && ++emptyRows > gapTolerance) {
                addLine(lines, start, lastInk, width, height);
                start = -1;
                lastInk = -1;
                emptyRows = 0;
            }
        }

        if (start >= 0) {
            addLine(lines, start, lastInk, width, height);
        }
        return lines;
    }

    private static void addLine(List<Rect> lines, int top, int bottom, int width, int height) {
        int padding = Math.max(2, (bottom - top + 1) / 8);
        int safeTop = Math.max(0, top - padding);
        int safeBottom = Math.min(height, bottom + padding + 1);
        if (safeBottom - safeTop >= MIN_WORD_HEIGHT) {
            lines.add(new Rect(0, safeTop, width, safeBottom));
        }
    }

    private static List<Rect> findWordBounds(boolean[] ink, int width, int height, Rect line) {
        List<Rect> words = new ArrayList<>();
        int lineHeight = line.height();
        int minInkPerColumn = Math.max(1, lineHeight / 16);
        int gapTolerance = Math.max(3, lineHeight / 3);
        int start = -1;
        int lastInk = -1;
        int emptyColumns = 0;

        for (int x = line.left; x < line.right; x++) {
            int columnInk = 0;
            for (int y = line.top; y < line.bottom; y++) {
                if (ink[y * width + x]) {
                    columnInk++;
                }
            }

            if (columnInk >= minInkPerColumn) {
                if (start < 0) {
                    start = x;
                }
                lastInk = x;
                emptyColumns = 0;
            } else if (start >= 0 && ++emptyColumns > gapTolerance) {
                addWord(words, ink, width, height, line, start, lastInk);
                start = -1;
                lastInk = -1;
                emptyColumns = 0;
            }
        }

        if (start >= 0) {
            addWord(words, ink, width, height, line, start, lastInk);
        }
        return words;
    }

    private static void addWord(List<Rect> words, boolean[] ink, int width, int height, Rect line, int left, int right) {
        int top = line.bottom;
        int bottom = line.top;

        for (int y = line.top; y < line.bottom; y++) {
            int offset = y * width;
            for (int x = left; x <= right; x++) {
                if (ink[offset + x]) {
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }

        if (bottom < top) {
            return;
        }

        int wordWidth = right - left + 1;
        int wordHeight = bottom - top + 1;
        if (wordWidth < MIN_WORD_WIDTH || wordHeight < MIN_WORD_HEIGHT) {
            return;
        }

        int paddingX = Math.max(2, wordHeight / 5);
        int paddingY = Math.max(2, wordHeight / 8);
        words.add(new Rect(
                Math.max(0, left - paddingX),
                Math.max(0, top - paddingY),
                Math.min(width, right + paddingX + 1),
                Math.min(height, bottom + paddingY + 1)
        ));
    }

    private static int otsuThreshold(int[] gray) {
        int[] histogram = new int[256];
        for (int value : gray) {
            histogram[value]++;
        }

        int total = gray.length;
        float sum = 0;
        for (int i = 0; i < 256; i++) {
            sum += i * histogram[i];
        }

        float sumB = 0;
        int wB = 0;
        int threshold = 0;
        float maxVariance = -1;

        for (int i = 0; i < 256; i++) {
            wB += histogram[i];
            if (wB == 0) continue;

            int wF = total - wB;
            if (wF == 0) break;

            sumB += (float) (i * histogram[i]);
            float mB = sumB / wB;
            float mF = (sum - sumB) / wF;
            float between = wB * (float) wF * (mB - mF) * (mB - mF);

            if (between > maxVariance) {
                maxVariance = between;
                threshold = i;
            }
        }
        return threshold;
    }

    private static int clampToByte(int value) {
        return Math.max(0, Math.min(255, value));
    }

    public static Bitmap toGrayscale(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        Bitmap grayscale = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int[] src = new int[width * height];
        bitmap.getPixels(src, 0, width, 0, 0, width, height);
        int[] out = new int[src.length];
        for (int i = 0; i < src.length; i++) {
            int p = src[i];
            int g = clampToByte(Math.round(0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)));
            out[i] = Color.argb(255, g, g, g);
        }
        grayscale.setPixels(out, 0, width, 0, 0, width, height);
        return grayscale;
    }

    public static Bitmap applyOtsuThreshold(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        int[] gray = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            gray[i] = Color.red(pixels[i]);
        }
        int threshold = otsuThreshold(gray);

        Bitmap binary = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int[] out = new int[pixels.length];
        for (int i = 0; i < gray.length; i++) {
            int v = gray[i] < threshold ? 0 : 255;
            out[i] = Color.argb(255, v, v, v);
        }
        binary.setPixels(out, 0, width, 0, 0, width, height);
        return binary;
    }

    public static Bitmap resizeForCrnn(Bitmap src, int targetWidth, int targetHeight) {
        float scale = (float) targetHeight / (float) src.getHeight();
        int scaledWidth = Math.max(1, Math.round(src.getWidth() * scale));
        Bitmap scaled = Bitmap.createScaledBitmap(src, scaledWidth > targetWidth ? targetWidth : scaledWidth, targetHeight, true);

        Bitmap padded = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(padded);
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(scaled, 0, 0, new Paint(Paint.FILTER_BITMAP_FLAG));
        if (scaled != src) scaled.recycle();
        return padded;
    }

    public static Bitmap resizeForSeg(Bitmap src, int targetSize) {
        int w = src.getWidth(), h = src.getHeight();
        float scale = Math.min((float) targetSize / w, (float) targetSize / h);
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        Bitmap scaled = Bitmap.createBitmap(src, 0, 0, w, h, matrix, true);
        Bitmap padded = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(padded);
        canvas.drawColor(Color.WHITE);
        int x = (targetSize - scaled.getWidth()) / 2;
        int y = (targetSize - scaled.getHeight()) / 2;
        canvas.drawBitmap(scaled, x, y, null);
        if (scaled != src) scaled.recycle();
        return padded;
    }

    public static Bitmap resizeAndPad(Bitmap bitmap, int targetWidth, int targetHeight) {
        return resizeForCrnn(bitmap, targetWidth, targetHeight);
    }
}
