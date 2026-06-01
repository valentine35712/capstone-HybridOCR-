package me.valentine.hybridocr;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;

public class ImagePreprocessor {

    private static final int CLASSIFIER_SIZE = 224;
    private static final int CRNN_HEIGHT = 32;
    private static final int CRNN_WIDTH = 128;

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
            // Fallback for very wide crops: fit the crop inside the fixed window.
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
