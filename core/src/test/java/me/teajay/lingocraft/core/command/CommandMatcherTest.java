package me.teajay.lingocraft.core.command;

import me.teajay.lingocraft.core.command.CommandMatcher.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The heard texts in {@link #findsTheItemInRecognisedText} are real results of the small Vosk models for Piper
 * voices from the phase 0 spike.
 */
class CommandMatcherTest {
    private static final Map<String, Map<String, String>> INVENTORY = Map.of(
            "en", inventory("Oak Log", "Diamond Pickaxe", "Deepslate Bricks", "Chainmail Chestplate", "Stone", "Dirt", "Oak Planks", "Torch", "Bread", "Crafting Table"),
            "de", inventory("Werkbank", "Akazienholzbretter", "Eisenbarren", "Diamantspitzhacke", "Ofen", "Steinschwert", "Eichenholztür",
                    "Goldbarren", "Bruchstein", "Eichenstamm", "Stein", "Erde", "Fackel", "Brot", "Eichenholzbretter"),
            "fr", inventory("Bûche de chêne", "Pioche en diamant", "Andésite", "Pierre", "Terre", "Torche", "Pain"),
            "es", inventory("Tronco de roble", "Pico de diamante", "Ahumador", "Piedra", "Tierra", "Antorcha", "Pan", "Pala"),
            "it", inventory("Tronco di quercia", "Piccone di diamante", "Affumicatore", "Pietra", "Terra", "Torcia", "Pane"));

    private static Map<String, String> inventory(String... names) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String name : names) {
            map.put(name, name);
        }
        return map;
    }

    private static Result<String> match(String language, String heard) {
        return new CommandMatcher(CommandLanguage.of(language).orElseThrow()).match(heard, INVENTORY.get(language));
    }

    private static Result.Match<String> matched(String language, String heard) {
        Result<String> result = match(language, heard);
        assertThat(result).as(heard).isInstanceOf(Result.Match.class);
        return (Result.Match<String>) result;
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
            es | toma el tronco de roble         | Tronco de roble
            es | toma el ahumado                 | Ahumador
            it | prendi il più con e di diamante | Piccone di diamante
            it | prendi la fumatore              | Affumicatore
            """)
    void findsTheItemInRecognisedText(String language, String heard, String expected) {
        assertThat(matched(language, heard).item()).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            fr | prends l'on des        | too far from "Andésite"
            es | toma el par            | one letter off a short name like "Pan" is too much
            en | take the elephant      | no such item
            en | ''                     | nothing heard
            """)
    void rejectsWhatIsNotClearlyAnItem(String language, String heard, String why) {
        assertThat(match(language, heard)).as(why).isNotInstanceOf(Result.Match.class);
    }

    @Test
    void asksBackWhenTwoItemsAreAboutEquallyClose() {
        Map<String, String> candidates = inventory("Eichenholzbretter", "Eichenholztreppe", "Stein");
        CommandMatcher matcher = new CommandMatcher(CommandLanguage.of("de").orElseThrow());

        assertThat(matcher.match("nimm die eichenholz bretter", candidates)).isInstanceOf(Result.Match.class);
        // only "eichenholz" and half a word: "bretter" or "treppe"?
        assertThat(matcher.match("nimm die eichenholz bret", candidates)).isInstanceOf(Result.Unclear.class);
    }

    @Test
    void reportsUnclearWithBothNames() {
        Map<String, String> candidates = inventory("Tronco de roble", "Tronco de abeto");
        Result<String> result = new CommandMatcher(CommandLanguage.of("es").orElseThrow()).match("toma el tronco de robeto", candidates);

        assertThat(result).isInstanceOfSatisfying(Result.Unclear.class,
                unclear -> assertThat(java.util.List.of(unclear.first(), unclear.second())).containsExactlyInAnyOrder("Tronco de roble", "Tronco de abeto"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            es | toma una piedra                 | Piedra             | 1
            es | toma dos piedras                | Piedra             | 2
            es | tomados antorchas               | Antorcha           | 2
            es | tomala piedra                   | Piedra             | 0
            es | toma treinta y dos antorchas    | Antorcha           | 32
            es | toma la piedra                  | Piedra             | 0
            it | prendi due torce                | Torcia             | 2
            it | prendi una torcia               | Torcia             | 1
            de | nimm einen eichenstamm          | Eichenstamm        | 1
            de | nimm zwei fackeln               | Fackel             | 2
            de | nimm den eichenstamm            | Eichenstamm        | 0
            fr | prends deux pierres             | Pierre             | 2
            fr | prends une torche               | Torche             | 1
            en | take a torch                    | Torch              | 1
            en | take sixty four stone           | Stone              | 64
            en | take the stone                  | Stone              | 0
            """)
    void readsTheAmount(String language, String heard, String item, int amount) {
        Result.Match<String> match = matched(language, heard);

        assertThat(match.item()).isEqualTo(item);
        assertThat(match.quantity()).isEqualTo(amount == 0 ? OptionalInt.empty() : OptionalInt.of(amount));
    }

    @Test
    void reportsWhetherTheVerbWasHeard() {
        assertThat(matched("de", "nimm den ofen").verbHeard()).isTrue();
        assertThat(matched("de", "neben den ofen").verbHeard()).isFalse();
    }

    @Test
    void acceptsTheItemNameAlone() {
        Result.Match<String> match = matched("en", "bread");

        assertThat(match.item()).isEqualTo("Bread");
        assertThat(match.verbHeard()).isFalse();
    }
}
