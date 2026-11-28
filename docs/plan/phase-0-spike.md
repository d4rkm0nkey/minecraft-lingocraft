# Phase 0 – Spike: Ergebnisse

Stand: 2026-11-28. Getestet auf Linux x64, Minecraft 26.3, Fabric (Client-Gametest) und NeoForge (nur Build).

## Übersicht

| Punkt | Ergebnis | Beleg |
|---|---|---|
| Itemnamen in der Lernsprache | **geht** | `ItemNamesClientGameTest`: „Tronco de roble“, Oberfläche bleibt Englisch („Durability: 7 / 9“) |
| Tooltip mit Namen in eigener Sprache | **geht** | Gametest: Tooltip-Zeilen „Tronco de roble“, „Eichenstamm“ |
| Suche in beiden Sprachen | **geht ohne eigenen Code** | Kreativ-Suche und Rezeptbuch-Suche indexieren alle Tooltip-Zeilen (`SessionSearchTrees.getTooltipLines`). Gametest findet „eichenst“ und „tronco de rob“ |
| Vosk im Minecraft-JVM | **geht** (Linux) | `SpeechClientGameTest`: „nimm die werkbank“ in 301 ms |
| Vosk mit Grammatik | **geht nicht für Deutsch** | siehe unten; Lösung: freie Erkennung + unscharfer Abgleich |
| Piper-Qualität und Aufwand | **geht** | ca. 0,3 s pro Name, ~12 KB pro `.ogg` |
| Befehlsbuch neben dem Rezeptbuch | **geht mit Mixin** | `AbstractRecipeBookScreen` legt Button und `leftPos` in `init()`/`initButton()` fest |
| macOS-Mikrofon | **offen** | Kein Mac verfügbar; muss ein Tester prüfen |
| Windows | **offen** | Natives sind im Jar, nicht getestet |
| NeoForge im Spiel | **offen** | Baut, kein Gametest |

## Sprachen umschalten

- `LanguageManagerMixin` hängt sich an das Ende von `LanguageManager.onResourceManagerReload` und setzt per `Language.inject` eine `DualLanguage`.
- Umgeleitet werden nur die Namensschlüssel registrierter Items und Blöcke (1.765 in Vanilla, Mods automatisch dabei). Andere `item.*`-Schlüssel wie `item.durability` bleiben in der Spielsprache.
- `TranslatableContents` merkt sich die Language-Instanz und übersetzt neu, sobald eine andere injiziert wird. Ein eigenes Invalidieren ist nicht nötig.
- Stolperstein: Item-Komponenten sind erst in einer Welt gebunden. Tests auf `ItemStack`-Namen müssen in einer Welt laufen.

## Spracherkennung

**Vokabular der kleinen Vosk-Modelle** (Wörter aus allen Item- und Blocknamen):

| Sprache | Wörter | fehlen im Modell | Namen komplett erkennbar mit Grammatik |
|---|---|---|---|
| en | 642 | 7 % | 89 % |
| de | 1.227 | **65 %** | **28 %** |
| fr | 686 | 16 % | 87 % |
| es | 658 | 12 % | 84 % |
| it | 686 | 11 % | 86 % |

Deutsche Komposita („Diamantspitzhacke“, „Bruchstein“) fehlen im Vokabular. Mit Grammatik wurde daraus z. B. „nimm die der fackel“.

**Lösung:** freie Erkennung, dann `CommandMatcher` (Kern): Verb und Artikel abtrennen, nur Buchstaben vergleichen (Levenshtein relativ zur Namenslänge, Schwelle 0,5).

| Gehört | Erkannt als |
|---|---|
| „nimm die diamant spitzhacke“ | Diamantspitzhacke |
| „neben den eisenwaren“ | Eisenbarren |
| „take the deep sleep bricks“ | Deepslate Bricks |
| „prendi il più con e di diamante“ | Piccone di diamante |

Ergebnis: 23 von 23 Testsätzen richtig, auch gegen alle ~1.850 Items als Kandidaten. Die Sätze stammen von Piper-Stimmen, also saubere Aussprache. Mit echten Lernenden wird die Quote sinken; das muss ein Test mit Menschen zeigen.

Beobachtung: Das deutsche Modell hört „nimm“ oft als „neben“. Der Abgleich nimmt deshalb das erste Wort immer als Verb. `Match.verbHeard()` sagt, ob es wie das Verb klang – nützlich als Aussprache-Feedback.

**Größe:** Das Vosk-Jar enthält Natives für Linux x64, Windows x64 und macOS (Universal, also auch Apple Silicon). Die Mod-Jar wächst dadurch auf **25,7 MB**. Linux ARM fehlt. Die Modelle (40–50 MB pro Sprache) werden heruntergeladen.

**Wartung:** Vosk 0.3.45 ist von Dezember 2022. Für den POC reicht das; mittelfristig sherpa-onnx als Alternative beobachten.

## Sprachausgabe (Piper)

| Sprache | Stimme | Lizenz |
|---|---|---|
| en | `en_US-ljspeech-medium` | Public Domain |
| de | `de_DE-thorsten-medium` | CC0 |
| fr | `fr_FR-siwis-medium` | CC-BY 4.0 (Namensnennung nötig) |
| es | `es_ES-davefx-medium` | CC0 |
| it | `it_IT-paola-medium` | CC0 |

`en_US-lessac` klingt gut, steht aber unter der Blizzard-2013-Lizenz und scheidet aus.

Aufwand: ~0,3 s pro Name auf der CPU, also ~9 Minuten pro Sprache. ~12 KB pro Name als Ogg Vorbis, also ~22 MB pro Sprache. Das Audio-Pack wird heruntergeladen, nicht ins Jar gepackt.

## Folgen für den Plan

1. STT: **freie Erkennung + `CommandMatcher`** statt Grammatik (README angepasst).
2. Die Jar ist durch Vosk ~26 MB groß. Alternative für später: Vosk-Natives als eigenes Jar pro Plattform.
3. Offene Tests auf Windows und macOS vor Phase 5 einplanen.

## Nachstellen

- Kern-Tests: `./gradlew :core:test`
- Spiel: `LINGOCRAFT_SPIKE_DIR=<dir> ./gradlew :fabric:runClientGameTest`. `<dir>` enthält `models/vosk-model-small-de-0.15` und `tts2/de-01.wav`. Ohne die Variable wird der Sprachtest übersprungen.
- Skripte in `tools/spike/`: `gen.py` (Piper), `VocabSpike.java` (Vokabular), `MatchSpike.java` (Erkennung + Abgleich).
