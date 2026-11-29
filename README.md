# LingoCraft

Learn a language while you play Minecraft. Items are named in the language you learn, the tooltip shows the name in your own language, names are read aloud, and you can take items with your voice.

**Minecraft 26.3 · Fabric and NeoForge · Java 25 · client only** (works on any server, also without the mod)

Languages: English, German, French, Spanish, Italian – each can be your own language or the one you learn.

## Features

- **Item names in the language you learn**, with article: *el tronco de roble*, *der polierte Diorit*, *l'andésite*. Menus stay in your game language.
- **Your own language in the tooltip**: the second line shows the name you know (*Eichenstamm*).
- **Search in both languages**: creative inventory and recipe book find *eichenstamm* and *tronco de roble*, accents optional (*azucar* finds *Azúcar*).
- **Names read aloud** when you switch the hotbar slot. Scrolling through the hotbar stays quiet, only the item you stop on is spoken. Volume: *Voice/Speech* slider.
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
| Audio pack: all item names and "take" sentences of the language | about 40 MB | [GitHub releases of this repository](https://github.com/d4rkm0nkey/minecraft-lingocraft/releases/tag/audio-packs-2) |

Every download is checked against a SHA-256 checksum. Speech recognition runs offline on your computer; nothing you say leaves it. The microphone is only on while you hold the push-to-talk key or practise in the book.

To help improve the recognition, you can set `"logVoiceCommands": true` in `config/lingocraft.json`. LingoCraft then keeps every voice command and every *Practice* recording as WAV file in `.minecraft/lingocraft/voice-log/`, plus what it heard and which item it chose in `.minecraft/lingocraft/voice-log.tsv` – on your computer only. Turn it off again and delete the folder when you are done.

## Development

- Core tests: `./gradlew :core:test`
- Game tests (start a real client): `./gradlew :fabric:runClientGameTest`. The speech tests need `LINGOCRAFT_SPIKE_DIR`, see `docs/plan/phase-0-spike.md`; without it they are skipped.
- Matching benchmark: `./gradlew :core:test --tests '*MatcherBenchmarkTest' -Pbenchmark` compares similarity measures on 1,500 recognitions in `core/src/test/resources/recognitions/`.
- Audio packs: `tools/audio-pack/README.md`. Articles and genders: `tools/genders/build.py`.
- Plan and decisions: `docs/plan/`.

## Credits

- Speech recognition: [Vosk](https://github.com/alphacep/vosk-api) by Alpha Cephei, Apache License 2.0; models from [alphacephei.com/vosk/models](https://alphacephei.com/vosk/models), Apache License 2.0.
- Spoken names are generated with [Piper](https://github.com/OHF-Voice/piper1-gpl) using these voices from [rhasspy/piper-voices](https://huggingface.co/rhasspy/piper-voices):
  - English: `en_US-ljspeech-medium`, trained on the [LJ Speech Dataset](https://keithito.com/LJ-Speech-Dataset/) (public domain).
  - German: `de_DE-thorsten-medium`, trained on [Thorsten-Voice](https://github.com/thorstenMueller/Thorsten-Voice) by Thorsten Müller (CC0).
  - **French: `fr_FR-siwis-medium`, trained on the [SIWIS French Speech Synthesis Database](https://datashare.is.ed.ac.uk/handle/10283/2353) by Pierre-Edouard Honnet, Alexandros Lazaridis, Philip N. Garner and Junichi Yamagishi, licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); fine-tuned from a model trained on the Hi-Fi TTS dataset (CC BY 4.0). The French audio pack is a derived work of this voice and shared under CC BY 4.0.**
  - Spanish: `es_ES-davefx-medium` (CC0).
  - Italian: `it_IT-paola-medium` (CC0).
- Item names come from Minecraft's own translations.

## License

Code: MIT, see `LICENSE`. Audio packs: see the voice licenses above.
