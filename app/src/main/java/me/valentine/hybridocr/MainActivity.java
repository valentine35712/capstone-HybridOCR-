package me.valentine.hybridocr;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textview.MaterialTextView;

import java.io.File;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private OcrViewModel viewModel;

    private Toolbar toolbar;
    private LinearProgressIndicator progressIndicator;
    private TextInputEditText resultEditText;
    private MaterialTextView statusText;
    private MaterialButton captureButton;
    private MaterialButton galleryButton;
    private MaterialButton shareButton;

    private Uri currentPhotoUri;

    private ActivityResultLauncher<String> galleryLauncher;
    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(OcrViewModel.class);

        bindViews();
        setupToolbar();
        setupLaunchers();
        observeViewModel();
        setupActions();
    }

    private void bindViews() {
        toolbar = findViewById(R.id.topAppBar);
        progressIndicator = findViewById(R.id.progressIndicator);
        resultEditText = findViewById(R.id.resultEditText);
        statusText = findViewById(R.id.statusText);
        captureButton = findViewById(R.id.captureButton);
        galleryButton = findViewById(R.id.galleryButton);
        shareButton = findViewById(R.id.shareButton);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.app_name);
        }
    }

    private void setupLaunchers() {
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        viewModel.processImageUri(uri);
                    }
                });

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                ok -> {
                    if (Boolean.TRUE.equals(ok) && currentPhotoUri != null) {
                        viewModel.processImageUri(currentPhotoUri);
                    }
                });

        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (Boolean.TRUE.equals(granted)) {
                        openCameraInternal();
                    } else {
                        Toast.makeText(this, R.string.camera_permission_required, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void observeViewModel() {
        viewModel.getUiState().observe(this, state -> {
            progressIndicator.setVisibility(state.isProcessing ? View.VISIBLE : View.GONE);
            statusText.setText(state.status);

            String currentText = resultEditText.getText() == null ? "" : resultEditText.getText().toString();
            if (!state.text.equals(currentText)) {
                resultEditText.setText(state.text);
                if (state.isProcessing) {
                    resultEditText.setSelection(resultEditText.getText() != null ? resultEditText.getText().length() : 0);
                }
            }

            if (state.errorMessage != null && !state.errorMessage.trim().isEmpty()) {
                Toast.makeText(this, state.errorMessage, Toast.LENGTH_LONG).show();
            }

            captureButton.setEnabled(!state.isProcessing);
            galleryButton.setEnabled(!state.isProcessing);
            shareButton.setEnabled(!state.isProcessing);
        });
    }

    private void setupActions() {
        captureButton.setOnClickListener(v -> requestCameraThenCapture());
        galleryButton.setOnClickListener(v -> openGallery());
        shareButton.setOnClickListener(v -> shareCurrentText());
    }

    private void requestCameraThenCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCameraInternal();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void openGallery() {
        galleryLauncher.launch("image/*");
    }

    private void openCameraInternal() {
        try {
            File photoFile = createImageFile();
            currentPhotoUri = FileProvider.getUriForFile(this, BuildConfig.APPLICATION_ID + ".fileprovider", photoFile);
            cameraLauncher.launch(currentPhotoUri);
        } catch (IOException e) {
            Toast.makeText(this, R.string.failed_to_create_image_file, Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        File dir = getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
        if (dir != null && !dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return File.createTempFile("JPEG_" + System.currentTimeMillis() + "_", ".jpg", dir);
    }

    private void shareCurrentText() {
        String text = resultEditText.getText() == null ? "" : resultEditText.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, R.string.nothing_to_share, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(intent, getString(R.string.share_ocr_text)));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}
