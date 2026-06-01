Repo-safe cleaned notebooks
===========================

These notebooks were copied from the working capstone notebooks and cleaned for repository upload by removing executed outputs, execution counts, and transient notebook metadata.

Recommended repo folder:
  notebooks/

Recommended order:
  01_final_integrated_pipeline.ipynb
  02_data_workflow_and_artifacts.ipynb
  03_text_type_router_training.ipynb
  04_printed_recognizer_training.ipynb
  05_handwritten_recognizer_training.ipynb
  06_model_compression_tflite.ipynb

Keep out of GitHub unless explicitly required:
  - raw dataset archives and extracted datasets
  - checkpoints/*.keras, *.h5, *.weights.h5
  - large TFRecord shards
  - Google Drive exports/zips containing model artifacts
  - old exploratory notebooks with misleading early metrics unless placed in an archive/ folder with a warning

No API keys, passwords, or real access tokens were detected in the recommended notebooks. Absolute Google Colab/Drive paths remain because they are part of reproducibility context, not credentials.
