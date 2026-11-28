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
       --voice voices/de_DE-thorsten-medium.onnx --voice-license CC0 --length-scale 1.3 \
       --language de_de --version 2 --out build/audio-packs-2 \
       --sentences build/sentences/de_de.tsv
   ```

   `--length-scale 1.3` spricht etwa 25 % langsamer als Piper normal; Version 1 war zu schnell für Lernende. Die Sätze kommen aus `./gradlew :core:exportSentences -PlangDir=<Sprachdateien>`. Für Französisch zusätzlich `--attribution` mit der CC-BY-Namensnennung (siehe Haupt-README).

   Ein abgebrochener Lauf setzt fort, wo er aufgehört hat. Mehrere Sprachen parallel nur mit fest zugewiesenen Kernen starten (`taskset -c 0-2 …`), sonst bremsen sich die Piper-Prozesse gegenseitig aus. Mit 3 Kernen pro Sprache dauert eine Sprache etwa 2 Stunden.
5. Die letzte Zeile der Ausgabe enthält `sha256` und `size`. Beides in `LanguageData` (`core`) eintragen.
6. Die Zips als Assets an ein neues GitHub-Release `audio-packs-<version>` hängen. Bestehende Assets nie ersetzen: ältere Mod-Versionen prüfen deren alte Prüfsumme.

Für eine neue Minecraft-Version mit neuen Items die Version erhöhen (`--version 2`, Release `audio-packs-2`), damit alte Mod-Versionen weiter ihr Pack finden.
