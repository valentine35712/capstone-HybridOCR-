package me.valentine.hybridocr;

public class OcrUiState {
    public final boolean isProcessing;
    public final String text;
    public final String status;
    public final long latencyMs;
    public final String errorMessage;

    public OcrUiState(boolean isProcessing, String text, String status, long latencyMs, String errorMessage) {
        this.isProcessing = isProcessing;
        this.text = text == null ? "" : text;
        this.status = status == null ? "" : status;
        this.latencyMs = latencyMs;
        this.errorMessage = errorMessage;
    }

    public static OcrUiState idle() {
        return new OcrUiState(false, "", "Idle", 0L, null);
    }

    public static OcrUiState processing(String partialText) {
        return new OcrUiState(true, partialText, "Processing…", 0L, null);
    }

    public static OcrUiState success(String fullText, long latencyMs) {
        String displayText = (fullText == null || fullText.trim().isEmpty()) ? "No text detected" : fullText;
        return new OcrUiState(false, displayText, "Completed • " + latencyMs + " ms", latencyMs, null);
    }

    public static OcrUiState error(String message) {
        return new OcrUiState(false, "", "Error", 0L, message == null ? "OCR failed" : message);
    }
}
