# LingoCraft – Gesamtplan (POC)

Ziel: Minecraft wird zum Sprachlern-Werkzeug. Items heißen in der Lernsprache, der Tooltip zeigt die eigene Sprache, die Suche versteht beide Sprachen, Itemnamen werden vorgelesen, und der Spieler steuert das Spiel mit Sprachbefehlen in der Lernsprache.

## Entscheidungen

| Thema | Entscheidung |
|---|---|
| Name / Repo | LingoCraft, `minecraft-lingocraft` |
| Plattform | Minecraft 26.3, Fabric und NeoForge, Java 25 |
| Seite | Nur Client. Läuft auf Vanilla-Servern. |
| Modus | Nur Itemnamen (`item.*`, `block.*`) in der Lernsprache, der Rest der Oberfläche bleibt in der eigenen Sprache |
| Sprachen | de, en, fr, es, it – jede Sprache kann eigene Sprache oder Lernsprache sein |
| TTS | Seit 0.2: Piper-Stimmen über sherpa-onnx 1.13.8 zur Laufzeit (siehe [tts-spike.md](tts-spike.md)), Download der Stimme beim Onboarding. Lizenz deshalb GPL-3.0-or-later. Bis 0.1: vorab erzeugte Audio-Packs |
| STT | Vosk, offline, freie Erkennung + unscharfer Abgleich (`CommandMatcher`). Grammatik scheidet aus, siehe [phase-0-spike.md](phase-0-spike.md) |
| Sätze lernen | **Befehlsbuch** im Inventar, funktioniert wie das Rezeptbuch, kein Item. Siehe [command-book.md](command-book.md) |

## Leitprinzipien der Architektur

1. **Pure-Java-Kern (`core`):** Config, Befehlsdaten, Grammatik-Erzeugung, Matching, Debounce/Cooldown, Artikel-Logik. Ohne Minecraft-Klassen, per JUnit testbar.
2. **Dünne Mixins:** Mixins melden nur Ereignisse oder hängen Widgets ein. Entscheidungen trifft der Kern.
3. **Daten statt Code:** Befehle, Vorlagen, Erklärungen und Artikel stehen in JSON-Dateien pro Sprache. Ein neuer Befehl braucht nur einen Daten-Eintrag und einen Executor.
4. **Module wie Talking Villagers:** `core`, `common`, `fabric`, `neoforge`, `build-logic`.

## Features

### 1. Sprachauswahl und Onboarding

- Config: `config/lingocraft.json` mit `nativeLanguage`, `targetLanguage`, TTS-Lautstärke, Push-to-Talk-Taste.
- Ist nichts gesetzt, öffnet beim ersten Titelbildschirm ein Onboarding-Screen: zwei Auswahlfelder (de/en/fr/es/it, Vorschlag für die eigene Sprache = aktuelle Spielsprache), „Mikrofon testen“ (Pegel und erkannter Text), Download des Sprachmodells mit Fortschritt. „Probe hören“ kommt mit den Audio-Packs in Phase 4.
- Daten liegen in `.minecraft/lingocraft/data/`, geprüft per SHA-256, entpackt erst in ein Temp-Verzeichnis. „Später“ fragt beim nächsten Spielstart wieder.
- Eigene Sprache und Lernsprache dürfen nicht gleich sein.
- Später änderbar über Mod Menu bzw. den NeoForge-Config-Screen.

### 2. Itemnamen in der Lernsprache, Tooltip in der eigenen Sprache

- Zwei `ClientLanguage`-Instanzen (eigene Sprache, Lernsprache), bei jedem Resource-Reload neu geladen.
- `DualLanguage` wird per `Language.inject` gesetzt: Schlüssel mit `item.` und `block.` liefern die Lernsprache, alles andere die eigene Sprache. Der Cache in `TranslatableContents` muss danach invalidiert werden.
- Tooltip: zusätzliche graue Zeile mit dem Namen in der eigenen Sprache (`ItemTooltipCallback` bzw. `ItemTooltipEvent`). Items mit eigenem Namen (Amboss) bekommen keine Zeile.
- Wenn ein Artikel bekannt ist, zeigt der Tooltip ihn mit an (z. B. *el tronco de roble*, *der polierte Diorit*). Siehe [Artikel](command-book.md#artikel-und-genus).
- Genus-Daten: `assets/lingocraft/genders/<sprache>.json`, erzeugt von `tools/genders/build.py` aus kleinen Kopfwort-Wörterbüchern (Deutsch: Wortendungen, sonst das erste Wort). Abdeckung: alle Namen außer den spanischen Spawn-Eiern („Generar aldeano“, kein Nomen). Stichprobenweise geprüft, nicht vollständig von Muttersprachlern.
- Artikelregeln im Kern (`Articles`): deutsche Adjektive werden schwach dekliniert („Polierter Diorit“ → „den polierten Diorit“), Elision im Französischen und Italienischen, „el hacha“, „lo scudo“.

### 3. Suche in beiden Sprachen

- Kreativ-Suche indexiert Tooltip-Zeilen; die zweite Zeile wird voraussichtlich automatisch mit indexiert (im Spike prüfen). Nach Sprachwechsel die Suchbäume neu aufbauen.
- Rezeptbuch: Mixin auf den Namensfilter, prüft beide Namen.
- Normalisierung: Groß-/Kleinschreibung ignoriert Vanilla. Akzente: `SessionSearchTreesMixin` indexiert jede Zeile zusätzlich ohne Akzente („azucar“ findet „Azúcar“).
- Nicht im POC: JEI, EMI, REI.

### 4. Itemname vorlesen

- Auslöser: ausgewählter Hotbar-Slot oder Item darin ändert sich (`ItemNameSpeaker`, jeden Client-Tick).
- Spam-Schutz im Kern (`SpeechThrottle`): 350 ms stabile Auswahl, dasselbe Item frühestens nach 5 s, mindestens 1 s zwischen zwei Namen, jede Änderung der Auswahl gibt höchstens einen Namen. Ein neuer Name bricht den laufenden ab.
- Kategorie „Stimme/Sprache“ (`SoundSource.VOICE`): Der Vanilla-Regler steuert die Lautstärke. Schalter „Itemnamen vorlesen“ im Setup.
- Audio: pro Sprache ein Audio-Pack mit allen Vanilla-Namen (1.849 `.ogg`, Stille an beiden Enden abgeschnitten), erzeugt von `tools/audio-pack/generate.py` mit Piper. Download wie das Sprachmodell nach `.minecraft/lingocraft/data/lingocraft-audio-<sprache>-2/`.
- Abspielen: `SoundBufferLibraryMixin` beantwortet `lingocraft:sounds/names/<sprache>/<schlüssel>.ogg` direkt aus dem Pack, ohne Resource-Reload.
- Veröffentlicht werden die Packs als Release-Assets `audio-packs-1` im GitHub-Repo.
- Items ohne Audio (andere Mods) bleiben stumm. TTS zur Laufzeit (sherpa-onnx) ist für später.

### 5. Sprachbefehl „take <item>“

- Push-to-Talk-Taste „Sprachbefehl (halten)“, Standard `V`, eigene Kategorie „LingoCraft“ in der Steuerung. Aufnahme nur ohne offenen Screen, höchstens 8 s, 16 kHz mono (`Recorder`).
- Vosk erkennt frei auf einem eigenen Thread; das Modell bleibt nach dem ersten Befehl geladen. Die kleinen Modelle kennen viele Itemnamen nicht (Deutsch: 65 % der Wörter fehlen), deshalb keine Grammatik.
- Vorlagen im Kern (`CommandLanguage`): `en` *take*, `de` *nimm*, `fr` *prends*, `es` *toma*/*coge*, `it` *prendi*. Artikel werden beim Abgleich ignoriert.
- Abgleich (`CommandMatcher`): höchstens 35 % Buchstaben-Abweichung, Namen bis 4 Buchstaben müssen genau stimmen (nur eine Endung wie ein Plural-s darf dazukommen). Liegt ein zweites Item fast gleich nah (Abstand < 0,1), fragt die Mod „X oder Y?“ statt zu raten. Klebt die Erkennung Verb und Zahl zusammen („tomados“), wird getrennt.
- Mengen: „una piedra“, „dos antorchas“, „zwei Fackeln“, „sixty four“ (1–12, 16, 20, 32, 64). Unbestimmter Artikel = 1, bestimmter oder keiner = ganzer Stapel. Im Überleben per Klicks: Stapel aufnehmen, N-mal Rechtsklick in einen freien Hotbar-Slot, Rest zurück.
- Kandidaten: Items im Inventar (Hotbar zuerst). Im Kreativmodus zusätzlich alle Items. Findet sich das Item nur außerhalb des Inventars: „du hast kein …“.
- Ausführung (`TakeCommand`) wie die mittlere Maustaste: in der Hotbar → Slot wählen; im Inventar → mit dem aktuellen Slot tauschen (Container-Klick `SWAP`, geht auf Vanilla-Servern); Kreativ → Item in einen freien Hotbar-Slot, sonst in den aktuellen.
- Rückmeldung in der Actionbar: erkannter Text mit ✔/✘ und, wenn das Gesagte abweicht, der korrekte Satz mit Artikel („→ nimm den Ofen“). Wechselt der Slot, wird der Name zusätzlich vorgelesen (Phase 4).
- Noch nicht: Befehl in der eigenen Sprache erkennen und in der Lernsprache zurückgeben (bräuchte ein zweites Modell).

### 6. Befehlsbuch

Siehe [command-book.md](command-book.md), Abschnitt „Umgesetzt (POC)“.

## Phasen

| # | Inhalt | Abnahme |
|---|---|---|
| 0 ✔ | **Spike:** Vosk im Minecraft-JVM (Linux, Windows, macOS; Mikrofon-Berechtigung, Latenz, Natives für ARM), Piper-Qualität für die 5 Sprachen, `DualLanguage`-Inject, Kreativ-Suche über Tooltips, Buch-Button im `InventoryScreen` neben dem Rezeptbuch | Kurze Notiz pro Punkt: geht / geht mit Umweg / geht nicht |
| 1 ✔ | Multiloader-Gerüst, Config, Onboarding, Download-Manager | Erststart fragt nach den Sprachen, Config bleibt erhalten (`SetupClientGameTest`) |
| 2 ✔ | `DualLanguage`, Tooltip, Artikeldaten | Inventar zeigt „tronco de roble“, Tooltip „Eichenstamm“ |
| 3 ✔ | Suche (Kreativ, Rezeptbuch) | „eiche“ und „roble“ finden denselben Block |
| 4 ✔ | Audio-Pack-Generator, Player, Debounce | Schnelles Scrollen spricht nur den Endslot (`SpeechThrottleTest`, `SpeakNamesClientGameTest`) |
| 5 ✔ | Push-to-Talk, Vosk, Matching, Swap, HUD | „toma el tronco de roble“ legt den Stamm in den aktuellen Slot, auch auf einem Vanilla-Server (`VoiceCommandClientGameTest`) |
| 6 ✔ | Befehlsbuch (Detail, Anhören, Üben) | Buch öffnet im Inventar wie das Rezeptbuch, Üben gibt Feedback |

```
0 ──► 1 ──► 2 ──► 3
            │
            ├──► 4 ──► 5 ──► 6
            └──────────────► 6 (Buch ohne Üben geht schon nach 2 und 4)
```

## Risiken

| Risiko | Umgang |
|---|---|
| macOS: Launcher ohne Mikrofon-Berechtigung, Aufnahme liefert Stille | Im Spike prüfen; Mikrofontest im Onboarding erkennt Stille und erklärt die Lösung |
| Vosk-Natives fehlen für eine Plattform | Spike; Sprachbefehle auf dieser Plattform deaktivieren, Rest der Mod läuft weiter |
| Artikel/Genus fehlen in den Vanilla-Sprachdateien | Eigene Datendateien (siehe command-book.md); fehlt ein Eintrag, ohne Artikel anzeigen |
| Itemnamen mit Argumenten (Tränke, Banner) | POC nutzt nur den Basisschlüssel |
| Lizenzen der Piper-Stimmen | Nur Stimmen mit freier Lizenz (MIT, CC-BY) wählen und im Audio-Pack nennen |
| Modrinth/CurseForge-Regeln zu Downloads | Es werden nur Daten geladen (Audio, Modelle), keine ausführbaren Dateien; im README offenlegen |
