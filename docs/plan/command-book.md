# Befehlsbuch

Der Spieler lernt die Sätze für Sprachbefehle in einem Buch, das im Inventar aufgeht – so wie das Rezeptbuch. Es ist kein Item, man muss es nicht craften oder finden.

## Verhalten

- Im `InventoryScreen` sitzt ein zweiter Button neben dem Rezeptbuch-Button (Buch-Symbol mit Sprechblase).
- Klick öffnet das Befehlsbuch als Panel links vom Inventar. Das Inventar rückt wie beim Rezeptbuch nach rechts.
- Rezeptbuch und Befehlsbuch schließen sich gegenseitig aus: Öffnet man eins, geht das andere zu.
- Der offene/geschlossene Zustand bleibt erhalten (wie beim Rezeptbuch), gespeichert in der Config.
- Zusätzlich eine Taste (Standard `B`), die das Inventar mit offenem Befehlsbuch öffnet.
- Kreativ-Inventar: Dort gibt es kein Rezeptbuch und keinen Platz für das Panel. Die Taste `B` öffnet im Kreativmodus deshalb einen eigenen Screen nur mit dem Buch.

## Aufbau

```
┌──────────────────────────────┐
│ [Items] [später: Bewegen …]  │  ← Reiter pro Kategorie
├──────────────────────────────┤
│ ▸ take …        nimm …       │  ← Liste: Lernsprache | eigene Sprache
│   drop …        (gesperrt)   │
├──────────────────────────────┤
│ take {item}             🔊   │  ← Detail: Vorlage groß, Anhören
│ nimm {item}                  │
│                              │
│ EN: Puts the item into the   │  ← Erklärung in der Lernsprache
│ slot you are holding.        │
│ DE: Legt das Item in den     │  ← Erklärung in der eigenen Sprache
│ Slot, den du gerade hältst.  │
│                              │
│ Beispiel: take the oak log 🔊│  ← Beispiel mit einem Item aus dem Inventar
│ [🎤 Üben]                    │
└──────────────────────────────┘
```

- **Liste:** jeder Befehl mit Vorlage in der Lernsprache und in der eigenen Sprache. Für den POC gibt es nur *take*. Die Liste ist trotzdem schon eine Liste, damit weitere Befehle nur Daten sind.
- **Detail:** Vorlage, Übersetzung, Erklärung in beiden Sprachen, Grammatik-Hinweis (z. B. „*prends* = Imperativ von *prendre*, 2. Person Singular“).
- **Beispiel:** nimmt ein Item, das der Spieler gerade im Inventar hat; ohne Inventar ein festes Beispiel aus den Daten. Klick auf ein Item im Inventar, während das Buch offen ist, setzt dieses Item ins Beispiel.
- **Anhören 🔊:** spielt Verb und Itemname aus dem Audio-Pack hintereinander (*toma* + *el tronco de roble*). Die Vorlagen und Beispielsätze werden im Audio-Pack zusätzlich als ganze Sätze erzeugt, damit sie natürlich klingen.
- **Üben 🎤:** wie Push-to-Talk, aber ohne den Befehl auszuführen. Das Buch zeigt das Erkannte und vergleicht es mit dem Beispielsatz („✓“ oder „Gehört: *tomo el tronco* – erwartet: *toma el tronco de roble*“).

## Daten

Pro Sprache eine Datei in `common/src/main/resources/assets/lingocraft/commands/<lang>.json`:

```json
{
  "take": {
    "templates": ["toma {item}", "coge {item}"],
    "display": "toma {item}",
    "explanation": "Pone el objeto en la casilla que tienes en la mano.",
    "grammar": "toma = imperativo de «tomar», tú",
    "exampleItem": "minecraft:oak_log"
  }
}
```

- `templates`: alle Formen, die die Erkennung akzeptiert.
- `display`: die Form, die das Buch lehrt.
- `explanation` und `grammar` werden immer aus beiden Sprachdateien gelesen: aus der Lernsprache und aus der eigenen Sprache.
- Der Kern lädt und prüft die Dateien (fehlende Sprache, unbekannter Platzhalter) und ist per JUnit testbar.

## Artikel und Genus

Die Vanilla-Sprachdateien kennen kein Genus. Für korrekte Sätze in de, fr, es und it braucht das Buch (und das HUD-Feedback) Artikel:

- Datei `assets/lingocraft/genders/<lang>.json`: Übersetzungsschlüssel → `m`, `f`, `n`, `p` (Plural), `mp`/`fp` (Plural mit Genus, es/it). Umgesetzt in Phase 2.
- Erzeugt von `tools/genders/build.py` aus Kopfwort-Wörterbüchern (`heads-<lang>.json`) plus `overrides-<lang>.json`; fehlende Einträge werden ohne Artikel gezeigt.
- Artikelregeln (bestimmt, Elision *l'*, *lo/gli* im Italienischen) liegen im Kern und sind getestet.
- Die Erkennung akzeptiert jeden oder keinen Artikel; gelehrt und vorgesprochen wird immer die korrekte Form.
- Nebeneffekt fürs Lernen: Der Tooltip kann den Artikel anzeigen (*der Eichenstamm*, *el tronco de roble*).

## Umgesetzt (POC)

- Button mit Buch-und-Feder-Symbol rechts neben dem Rezeptbuch-Button (`InventoryScreenMixin`). Offen/zu wird in der Config gespeichert; Rezeptbuch und Befehlsbuch schließen sich gegenseitig.
- Panel an der Stelle des Rezeptbuchs (147 × 166), das Inventar rückt nach rechts. Klicks auf das Panel gelten nicht als „außerhalb“, ein getragenes Item fällt also nicht.
- Inhalt (`CommandBookPanel`): Vorlage in Lern- und eigener Sprache, Erklärung in beiden Sprachen, Grammatik-Hinweis in der Lernsprache, Beispiel mit Item-Symbol in beiden Sprachen mit Artikel, „Anhören“, „Üben“ (3 s Aufnahme, Vergleich mit dem Beispielsatz).
- Klick auf ein Item im Inventar setzt es ins Beispiel (der normale Klick passiert trotzdem).
- „Anhören“ spielt den ganzen Satz aus dem Audio-Pack (`take.<schlüssel>.ogg`, erzeugt aus `:core:exportSentences`), ohne Satz wenigstens den Namen.
- Taste `B` öffnet das Inventar mit Buch; im Kreativmodus und bei zu schmalem Fenster öffnet das Buch als eigener Screen (`CommandBookScreen`).
- Abweichungen vom Entwurf: keine Liste und keine Reiter, solange es nur *take* gibt; keine Überschrift, damit Beispiel und Übersetzung Platz haben; der Grammatik-Hinweis steht nur in der Lernsprache.

## Satzvorlagen und Vorlesen (0.2)

- Vier Vorlagen (`SentenceTemplates`, Kern): *take* („nimm den Eichenstamm“, auch Sprachbefehl), *look* („Sieh, dort ist eine Eichentür.“), *see* („Ich sehe eine blaue Wolle.“), *give* („Gib mir einen Smaragd.“), in allen fünf Sprachen. Wechsel mit ‹ › neben der Vorlage.
- Unbestimmter Artikel mit Fall und Adjektivendung (`Articles.withIndefiniteArticle`): „ein polierter Diorit“/„einen polierten Diorit“, „uno smeraldo“, „un'ascia“, „un hacha“, Plural („dort sind Eichenholzbretter“, „ci sono dei mattoni“).
- Stoffnamen (`Countability`, nach dem Kopfwort): kein zählbarer Artikel, sondern nichts oder Teilungsartikel: „Ich sehe roten Sand“, „vedo della sabbia“, „je vois du sable“.
- Jede Zeile in der Lernsprache ist anklickbar und wird vorgelesen (`Speech`, sherpa-onnx); Zeichen wie „=“ oder Klammern werden vorher entfernt (`SpeakableText`).
- Üben vergleicht mit dem Satz der gewählten Vorlage.

## Später

- Weitere Befehle (*drop*, *eat*, *equip*, *craft*) schalten sich nach und nach frei, z. B. per Advancement („Nutze *take* 10-mal“). Gesperrte Befehle stehen grau in der Liste.
- Fortschritt pro Befehl im Buch (Anzahl erfolgreicher Nutzungen).
- Reiter „Wörter“: zuletzt vorgelesene oder oft falsch erkannte Itemnamen zum Wiederholen.

## Technische Umsetzung

- Mixin bzw. Screen-Event in `InventoryScreen`: Button hinzufügen, Panel-Widget anlegen, `leftPos` wie beim `RecipeBookComponent` verschieben, Klicks und Tasten zuerst an das Panel geben.
- Panel als eigenes Widget (`CommandBookComponent`) mit Vanilla-Widgets, keine UI-Bibliothek.
- Im Spike (Phase 0) prüfen: Wie sauber lässt sich das Rezeptbuch-Layout in 26.3 erweitern (`AbstractRecipeBookScreen`), und reicht ein Screen-Event von Fabric/NeoForge oder ist ein Mixin nötig?
