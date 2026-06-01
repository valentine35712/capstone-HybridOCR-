package me.valentine.hybridocr;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OcrViewModel extends AndroidViewModel {

    private final MutableLiveData<OcrUiState> uiState = new MutableLiveData<>(OcrUiState.idle());
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private HybridOcrHelper ocrHelper;
    private final StringBuilder currentResultText = new StringBuilder();

    public OcrViewModel(@NonNull Application application) {
        super(application);
        uiState.setValue(new OcrUiState(true, "", "Initializing OCR models...", 0L, null));
        executorService.execute(() -> {
            try {
                ocrHelper = new HybridOcrHelper(application);
                uiState.postValue(OcrUiState.idle());
            } catch (Exception e) {
                uiState.postValue(OcrUiState.error("Failed to initialize OCR: " + e.getMessage()));
            }
        });
    }

    public LiveData<OcrUiState> getUiState() {
        return uiState;
    }

    public void processImageUri(Uri uri) {
        if (ocrHelper == null) {
            uiState.setValue(OcrUiState.error("OCR not initialized"));
            return;
        }

        currentResultText.setLength(0);
        uiState.setValue(OcrUiState.processing(""));

        executorService.execute(() -> {
            try {
                Bitmap bitmap = loadBitmap(uri);
                if (bitmap == null) {
                    uiState.postValue(OcrUiState.error("Failed to load image"));
                    return;
                }

                ocrHelper.processImage(bitmap, new HybridOcrHelper.RecognitionListener() {
                    @Override
                    public void onWordRecognized(String word) {
                        if (currentResultText.length() > 0) {
                            currentResultText.append(" ");
                        }
                        currentResultText.append(word);
                        uiState.postValue(OcrUiState.processing(currentResultText.toString()));
                    }

                    @Override
                    public void onComplete(String fullText, long latencyMs, String mode) {
                        uiState.postValue(OcrUiState.success(fullText, latencyMs));
                        bitmap.recycle();
                    }

                    @Override
                    public void onError(String message) {
                        uiState.postValue(OcrUiState.error(message));
                        bitmap.recycle();
                    }
                });

            } catch (Exception e) {
                uiState.postValue(OcrUiState.error(e.getMessage() != null ? e.getMessage() : "OCR failed"));
            }
        });
    }

    private Bitmap loadBitmap(Uri uri) {
        try (InputStream is = getApplication().getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(is);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (ocrHelper != null) {
            ocrHelper.close();
        }
        executorService.shutdownNow();
    }
}
