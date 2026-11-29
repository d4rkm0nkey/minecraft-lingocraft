# Third-party software and data

| Component | Used for | License |
|---|---|---|
| [Vosk API](https://github.com/alphacep/vosk-api) (bundled) | speech recognition | Apache 2.0 |
| Vosk models (downloaded) | speech recognition | Apache 2.0 |
| [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) 1.13.8 (bundled) | speech synthesis with Piper voices | Apache 2.0 |
| [eSpeak NG](https://github.com/espeak-ng/espeak-ng) (inside the sherpa-onnx native library, `espeak-ng-data` in the voice downloads) | turning text into phonemes | GPL-3.0-or-later |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime) (bundled with sherpa-onnx) | running the voice models | MIT |
| [Piper voices](https://huggingface.co/rhasspy/piper-voices) (downloaded, converted by sherpa-onnx) | voices | see README, *Credits* |

eSpeak NG is GPL-3.0-or-later; because the mod ships it inside the sherpa-onnx native library, LingoCraft as a whole is distributed under GPL-3.0-or-later. Source code of eSpeak NG: https://github.com/espeak-ng/espeak-ng, of sherpa-onnx 1.13.8: https://github.com/k2-fsa/sherpa-onnx/tree/v1.13.8.
