# HybridOCR

HybridOCR is an Android OCR prototype with a crop-level text-type router and separate printed and handwritten CRNN recognizers. The repository contains the Android source, training notebooks, Gradle wrapper, and the TFLite assets used by the app.

## Repository Layout

- `app/` - Android application source, resources, tests, and packaged TFLite assets.
- `notebooks/` - Data preparation, training, evaluation, and model compression notebooks.
- `gradle/`, `gradlew`, `gradlew.bat` - Gradle wrapper and project build files.

## Notes

- Local Android Studio metadata and build outputs are ignored.
- Large archival model artifacts are excluded from git; app runtime models live under `app/src/main/assets/`.
- `local.properties` is intentionally ignored because it contains machine-specific SDK paths.
