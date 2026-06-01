# Archived Model Artifacts

`detection_model.tflite` was moved here from `app/src/main/assets/` during the detection architecture fix.

The Android runtime does not use this model. Inspection showed a float32 TFLite model with input `[1,3,800,600]` and outputs `[1,400,300,2]` plus `[1,32,400,300]`, but no repository metadata, labels, manifest, or postprocessing code explains how to convert those tensors into word bounding boxes.

Do not move this model back into runtime assets unless a tested detector adapter and postprocessing contract are added.
