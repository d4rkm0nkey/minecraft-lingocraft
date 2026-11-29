# Machbarkeitstest: Sprachausgabe zur Laufzeit

Stand: 2026-11-29. Linux x64, Minecraft 26.3, Fabric.

Ziel: Beliebige Texte im Spiel vorlesen (Erklärungen im Befehlsbuch, Satzvorlagen wie „Ich sehe eine blaue Wolle“), statt jeden Satz vorab als Datei zu erzeugen.

## Ergebnis

| Punkt | Ergebnis |
|---|---|
| sherpa-onnx 2.x (aktuell) | **geht nicht**: seit 2.0 ohne eSpeak, Piper-Stimmen können keinen Text mehr in Laute umwandeln („Failed to convert … to token IDs“) |
| sherpa-onnx 1.13.8 (letzte mit eSpeak) | **geht**, Java-Jars für Linux, Windows, macOS (x64 und ARM) |
| Ladezeit einer Stimme | ~0,55 s (einmal pro Sprache) |
| Zeit pro Satz | 60–110 ms für 1,3–2,4 s Sprache (2 Threads) |
| Verständlichkeit | Vosk erkennt die Sätze fast wörtlich zurück: „vedo una lana blu“, „dammi uno smeraldo“, „ich sehe eine blaue wolle“, „gib mir einen smaragd“ |
| Im Spiel | **geht**: `TtsClientGameTest` lädt die Natives im Mod-Classloader, erzeugt den Satz und spielt ihn über die Sound-Engine (`GeneratedSounds`) |
| Download pro Sprache | Stimme 67 MB (entpackt 79 MB, davon 19 MB eSpeak-Daten); heutiges Audio-Pack 42–47 MB |
| Mod-Datei | +~10 MB native Bibliothek pro Plattform, ~63 MB für alle sechs |

## Haken

1. **Lizenz:** eSpeak-ng ist fest in `libsherpa-onnx-jni` eingebaut und steht unter der GPL-3.0. Wer die Mod mit dieser Bibliothek verteilt, muss die GPL einhalten; praktisch heißt das: LingoCraft unter GPL-3.0 statt MIT. Genau deshalb hat sherpa-onnx eSpeak in 2.0 entfernt.
2. **Eingefrorene Version:** 1.13.8 bekommt für diesen Weg keine Updates mehr.
3. **Größe:** Mod-Datei mit Vosk und sherpa ~90 MB. Könnte sherpa auch die Spracherkennung übernehmen (es kann Whisper und andere Modelle), fiele Vosk (26 MB) weg.
4. **Text muss sprechbar sein:** „Prendi = imperativo“ wird „prendi *uguale* imperativo“. Erklärungen brauchen eine Vorlese-Fassung ohne Zeichen wie „=“.

## Alternative ohne GPL

Vorab erzeugte Dateien wie heute, für Satzvorlagen zusammengesetzt aus zwei Teilen: Satzrahmen („Ich sehe“, „Gib mir“, „Vedo“) plus Item-Phrase mit unbestimmtem Artikel („eine blaue Wolle“, „einen Smaragd“, „uno smeraldo“). Pro Sprache ein bis zwei Dateien mehr pro Item (~20–40 MB), wenige Rahmen. Nachteil: hörbare Nahtstelle zwischen Rahmen und Phrase, neue Vorlagen nur mit neuen Packs, Erklärungen nur als feste Dateien.

## Nachstellen

- `tools/spike/TtsSpike.java` (außerhalb des Spiels, mit Vosk-Gegenprobe)
- `TtsClientGameTest` mit `LINGOCRAFT_SPIKE_DIR=$PWD/.spike`; braucht `.spike/sherpa/sherpa-onnx-*-1.13.8.jar` und `.spike/tts/vits-piper-it_IT-paola-medium` von den sherpa-onnx-Releases (`tts-models`).
