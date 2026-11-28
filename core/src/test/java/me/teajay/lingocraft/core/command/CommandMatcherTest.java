package me.teajay.lingocraft.core.command;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The heard texts are real results of the small Vosk models for Piper voices from the phase 0 spike.
 */
class CommandMatcherTest {
    private static final Map<String, Map<String, String>> INVENTORY = Map.of(
            "en", inventory("Oak Log", "Diamond Pickaxe", "Deepslate Bricks", "Chainmail Chestplate", "Stone", "Dirt", "Oak Planks", "Torch", "Bread", "Crafting Table"),
            "de", inventory("Werkbank", "Akazienholzbretter", "Eisenbarren", "Diamantspitzhacke", "Ofen", "Steinschwert", "Eichenholztür",
                    "Goldbarren", "Bruchstein", "Eichenstamm", "Stein", "Erde", "Fackel", "Brot", "Eichenholzbretter"),
            "fr", inventory("Bûche de chêne", "Pioche en diamant", "Andésite", "Pierre", "Terre", "Torche", "Pain"),
            "es", inventory("Tronco de roble", "Pico de diamante", "Ahumador", "Piedra", "Tierra", "Antorcha", "Pan"),
            "it", inventory("Tronco di quercia", "Piccone di diamante", "Affumicatore", "Pietra", "Terra", "Torcia", "Pane"));

    private static Map<String, String> inventory(String... names) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String name : names) {
            map.put(name, name);
        }
        return map;
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            en | taking oak log                  | Oak Log
            en | take the diamond pick axe       | Diamond Pickaxe
            en | take the deep sleep bricks      | Deepslate Bricks
            en | take the chain now chest plate  | Chainmail Chestplate
            de | nimm die werkbank               | Werkbank
            de | nimm die akazien holzbretter    | Akazienholzbretter
            de | neben den eisenwaren            | Eisenbarren
            de | nimm die diamant spitzhacke     | Diamantspitzhacke
            de | neben den ofen                  | Ofen
            de | nimm das stein schwert          | Steinschwert
            de | nimm die eichenholz tür         | Eichenholztür
            de | neben den goldbarren            | Goldbarren
            de | nimm bruchsteinen               | Bruchstein
            de | neben den eichenstamm           | Eichenstamm
            fr | prends la bûche de chêne        | Bûche de chêne
            fr | prends la pioche en diamant     | Pioche en diamant
            fr | prends l'on des                 | Andésite
            es | toma el tronco de roble         | Tronco de roble
            es | toma el ahumado                 | Ahumador
            it | prendi il più con e di diamante | Piccone di diamante
            it | prendi la fumatore              | Affumicatore
            """)
    void findsTheItemInRecognisedText(String language, String heard, String expected) {
        CommandMatcher matcher = new CommandMatcher(CommandLanguage.of(language).orElseThrow());

        assertThat(matcher.match(heard, INVENTORY.get(language)))
                .hasValueSatisfying(match -> assertThat(match.item()).isEqualTo(expected));
    }

    @Test
    void reportsWhetherTheVerbWasHeard() {
        CommandMatcher matcher = new CommandMatcher(CommandLanguage.of("de").orElseThrow());

        assertThat(matcher.match("nimm den ofen", INVENTORY.get("de")).orElseThrow().verbHeard()).isTrue();
        assertThat(matcher.match("neben den ofen", INVENTORY.get("de")).orElseThrow().verbHeard()).isFalse();
    }

    @Test
    void acceptsTheItemNameAlone() {
        CommandMatcher matcher = new CommandMatcher(CommandLanguage.of("en").orElseThrow());

        assertThat(matcher.match("bread", INVENTORY.get("en"))).hasValueSatisfying(match -> {
            assertThat(match.item()).isEqualTo("Bread");
            assertThat(match.verbHeard()).isFalse();
        });
    }

    @Test
    void rejectsTextThatIsNoItem() {
        CommandMatcher matcher = new CommandMatcher(CommandLanguage.of("en").orElseThrow());

        assertThat(matcher.match("take the elephant", INVENTORY.get("en"))).isEmpty();
        assertThat(matcher.match("", INVENTORY.get("en"))).isEmpty();
    }
}
