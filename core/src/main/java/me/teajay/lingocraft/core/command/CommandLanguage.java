package me.teajay.lingocraft.core.command;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Verbs, articles and number words of one language for the "take" command.
 * <p>
 * Indefinite articles double as "one" ("toma una piedra" takes one stone), definite articles mean no amount (the
 * whole stack). Number words are stored in the form {@link TextNormalizer#words} produces (lower case, no accents).
 *
 * @param takeVerbs the forms of "take" that are accepted, the first one is taught
 * @param articles  definite and other articles without an amount, ignored when matching
 * @param numbers   number words and indefinite articles to the amount they stand for
 */
public record CommandLanguage(List<String> takeVerbs, Set<String> articles, Map<String, Integer> numbers) {
    private static final Map<String, CommandLanguage> LANGUAGES = Map.of(
            "en", new CommandLanguage(List.of("take"), Set.of("the", "some"), numbers(
                    "a 1, an 1, one 1, two 2, three 3, four 4, five 5, six 6, seven 7, eight 8, nine 9, ten 10, eleven 11, twelve 12, "
                            + "sixteen 16, twenty 20, thirty two 32, sixty four 64")),
            "de", new CommandLanguage(List.of("nimm"), Set.of("den", "die", "das", "der", "etwas"), numbers(
                    "ein 1, eine 1, einen 1, eins 1, zwei 2, drei 3, vier 4, fünf 5, sechs 6, sieben 7, acht 8, neun 9, zehn 10, "
                            + "elf 11, zwölf 12, sechzehn 16, zwanzig 20, zweiunddreißig 32, vierundsechzig 64")),
            "fr", new CommandLanguage(List.of("prends"), Set.of("le", "la", "les", "l", "des", "du"), numbers(
                    "un 1, une 1, deux 2, trois 3, quatre 4, cinq 5, six 6, sept 7, huit 8, neuf 9, dix 10, onze 11, douze 12, "
                            + "seize 16, vingt 20, trente deux 32, soixante quatre 64")),
            "es", new CommandLanguage(List.of("toma", "coge"), Set.of("el", "la", "los", "las", "unos", "unas"), numbers(
                    "un 1, una 1, uno 1, dos 2, tres 3, cuatro 4, cinco 5, seis 6, siete 7, ocho 8, nueve 9, diez 10, once 11, doce 12, "
                            + "dieciséis 16, veinte 20, treinta y dos 32, sesenta y cuatro 64")),
            "it", new CommandLanguage(List.of("prendi"), Set.of("il", "lo", "la", "i", "gli", "le", "l"), numbers(
                    "un 1, uno 1, una 1, due 2, tre 3, quattro 4, cinque 5, sei 6, sette 7, otto 8, nove 9, dieci 10, undici 11, "
                            + "dodici 12, sedici 16, venti 20, trentadue 32, sessantaquattro 64")));

    /** @param shortCode e.g. {@code de} */
    public static Optional<CommandLanguage> of(String shortCode) {
        return Optional.ofNullable(LANGUAGES.get(shortCode));
    }

    /** "two 2, sixty four 64" with the words normalised like recognised text. */
    private static Map<String, Integer> numbers(String list) {
        Map<String, Integer> numbers = new HashMap<>();
        for (String entry : list.split(",")) {
            String trimmed = entry.trim();
            int space = trimmed.lastIndexOf(' ');
            numbers.put(TextNormalizer.words(trimmed.substring(0, space)), Integer.parseInt(trimmed.substring(space + 1)));
        }
        return Map.copyOf(numbers);
    }
}
