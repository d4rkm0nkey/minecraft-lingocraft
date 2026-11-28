# Audio-Packs erzeugen

Ein Audio-Pack enthält alle Vanilla-Item- und Blocknamen einer Sprache als `.ogg`, gesprochen von einer Piper-Stimme. Die Mod lädt es beim Einrichten herunter.

## Stimmen

| Sprache | Stimme | Lizenz |
|---|---|---|
| en_us | [en_US-ljspeech-medium](https://huggingface.co/rhasspy/piper-voices/tree/main/en/en_US/ljspeech/medium) | Public Domain |
| de_de | [de_DE-thorsten-medium](https://huggingface.co/rhasspy/piper-voices/tree/main/de/de_DE/thorsten/medium) | CC0 |
| fr_fr | [fr_FR-siwis-medium](https://huggingface.co/rhasspy/piper-voices/tree/main/fr/fr_FR/siwis/medium) | CC-BY 4.0 – Namensnennung: SIWIS French Speech Synthesis Database |
| es_es | [es_ES-davefx-medium](https://huggingface.co/rhasspy/piper-voices/tree/main/es/es_ES/davefx/medium) | CC0 |
| it_it | [it_IT-paola-medium](https://huggingface.co/rhasspy/piper-voices/tree/main/it/it_IT/paola/medium) | CC0 |

`en_US-lessac` klingt besser, steht aber unter der Blizzard-2013-Lizenz und ist deshalb nicht erlaubt.

## Ablauf

1. `python3 -m venv venv && venv/bin/pip install piper-tts`, dazu `ffmpeg` mit libvorbis.
2. Stimmen (`.onnx` und `.onnx.json`) von den Links oben laden.
3. Sprachdateien der Minecraft-Version holen: `en_us.json` aus dem Client-Jar, die anderen aus dem Asset-Index (`minecraft/lang/<sprache>.json`).
4. Pro Sprache:

   ```sh
   venv/bin/python tools/audio-pack/generate.py --lang lang/de_de.json --english lang/en_us.json \
       --voice voices/de_DE-thorsten-medium.onnx --voice-license CC0 \
       --language de_de --version 1 --out build/audio-packs
   ```

   Die fünf Sprachen laufen parallel in etwa 45 Minuten (16 Kerne). Ein abgebrochener Lauf setzt fort, wo er aufgehört hat.
5. Die letzte Zeile der Ausgabe enthält `sha256` und `size`. Beides in `LanguageData` (`core`) eintragen.
6. Die Zips als Assets an das GitHub-Release `audio-packs-1` hängen.

Für eine neue Minecraft-Version mit neuen Items die Version erhöhen (`--version 2`, Release `audio-packs-2`), damit alte Mod-Versionen weiter ihr Pack finden.
