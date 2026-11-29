# LingoCraft

Learn a language while you play Minecraft. Items are named in the language you learn, the tooltip shows the name in your own language, names are read aloud, and you can take items with your voice.

**Minecraft 26.3 · Fabric and NeoForge · Java 25 · client only** (works on any server, also without the mod)

Languages: English, German, French, Spanish, Italian – each can be your own language or the one you learn.

## Features

- **Item names in the language you learn**, with article: *el tronco de roble*, *der polierte Diorit*, *l'andésite*. Menus stay in your game language.
- **Your own language in the tooltip**: the second line shows the name you know (*Eichenstamm*).
- **Search in both languages**: creative inventory and recipe book find *eichenstamm* and *tronco de roble*, accents optional (*azucar* finds *Azúcar*).
- **Names read aloud** with their article when you switch the hotbar slot; LingoCraft speaks any text with an offline voice. Scrolling through the hotbar stays quiet, only the item you stop on is spoken. Volume: *Voice/Speech* slider.
- **Voice command "take"**: hold **V** and say *toma el tronco de roble* – the oak log lands in your hand, like the middle mouse button. Amounts work too: *toma dos antorchas*, *toma una piedra*. The action bar shows what was understood and the correct sentence. If two items sound alike, LingoCraft asks instead of guessing.
- **Command book** next to the recipe book (or key **B**): the command in both languages, explanation, grammar hint, an example with an item from your inventory, *Listen* and *Practice*.

## Installation

1. Install the mod (Fabric: also [Fabric API](https://modrinth.com/mod/fabric-api); [Mod Menu](https://modrinth.com/mod/modmenu) for the settings button).
2. Start Minecraft. On the first start LingoCraft asks for your languages and downloads the data for the language you learn.

### Downloads

LingoCraft downloads data, never code, into `.minecraft/lingocraft/data/`:

| What | Size | From |
|---|---|---|
| Speech recognition model ([Vosk](https://alphacephei.com/vosk/models), small model of the language) | 40–50 MB | alphacephei.com |
| Voice for the language (Piper voice for [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx), with eSpeak NG data) | about 59 MB | [GitHub releases of this repository](https://github.com/d4rkm0nkey/minecraft-lingocraft/releases/tag/voices-1) |

Every download is checked against a SHA-256 checksum. Speech recognition runs offline on your computer; nothing you say leaves it. The microphone is only on while you hold the push-to-talk key or practise in the book.

To help improve the recognition, you can set `"logVoiceCommands": true` in `config/lingocraft.json`. LingoCraft then keeps every voice command and every *Practice* recording as WAV file in `.minecraft/lingocraft/voice-log/`, plus what it heard and which item it chose in `.minecraft/lingocraft/voice-log.tsv` – on your computer only. Turn it off again and delete the folder when you are done.

## Development

- Core tests: `./gradlew :core:test`
- Game tests (start a real client): `./gradlew :fabric:runClientGameTest`. The speech tests need `LINGOCRAFT_SPIKE_DIR`, see `docs/plan/phase-0-spike.md`; without it they are skipped.
- Matching benchmark: `./gradlew :core:test --tests '*MatcherBenchmarkTest' -Pbenchmark` compares similarity measures on 1,500 recognitions in `core/src/test/resources/recognitions/`.
- Voices: `tools/voices/build.sh`. Articles and genders: `tools/genders/build.py`.
- Plan and decisions: `docs/plan/`.

## Credits

- Speech recognition: [Vosk](https://github.com/alphacep/vosk-api) by Alpha Cephei, Apache License 2.0; models from [alphacephei.com/vosk/models](https://alphacephei.com/vosk/models), Apache License 2.0.
- Speech synthesis: [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) (Apache 2.0) with [eSpeak NG](https://github.com/espeak-ng/espeak-ng) (GPL-3.0-or-later) and these [Piper voices](https://huggingface.co/rhasspy/piper-voices):
  - English: `en_US-ljspeech-medium`, trained on the [LJ Speech Dataset](https://keithito.com/LJ-Speech-Dataset/) (public domain).
  - German: `de_DE-thorsten-medium`, trained on [Thorsten-Voice](https://github.com/thorstenMueller/Thorsten-Voice) by Thorsten Müller (CC0).
  - **French: `fr_FR-siwis-medium`, trained on the [SIWIS French Speech Synthesis Database](https://datashare.is.ed.ac.uk/handle/10283/2353) by Pierre-Edouard Honnet, Alexandros Lazaridis, Philip N. Garner and Junichi Yamagishi, licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); fine-tuned from a model trained on the Hi-Fi TTS dataset (CC BY 4.0). The French voice download is shared under CC BY 4.0.**
  - Spanish: `es_ES-davefx-medium` (CC0).
  - Italian: `it_IT-paola-medium` (CC0).
- Item names come from Minecraft's own translations.

Earlier versions downloaded pre-generated audio packs (releases `audio-packs-1` and `audio-packs-2`); they stay available for those versions.

## License

LingoCraft is free software under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`), see `LICENSE`. You may use, change and share it; versions you share must stay under the same license with their source code.

The mod bundles [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) 1.13 (Apache 2.0), which contains [eSpeak NG](https://github.com/espeak-ng/espeak-ng) (GPL-3.0-or-later), and [ONNX Runtime](https://github.com/microsoft/onnxruntime) (MIT). See `THIRD_PARTY.md`. Versions up to `0.1.0-alpha.1` (before December 2026) were published under the MIT license.
