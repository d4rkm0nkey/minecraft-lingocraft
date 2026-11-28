package me.teajay.lingocraft.core.command;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Verbs and articles of one language for the "take" command.
 * <p>
 * Spike version: hard coded. Phase 5/6 moves this into {@code assets/lingocraft/commands/<lang>.json}
 * together with the explanations for the command book.
 *
 * @param takeVerbs the forms of "take" that are accepted, the first one is taught
 * @param articles  articles that may stand before the item name, they are ignored when matching
 */
public record CommandLanguage(List<String> takeVerbs, Set<String> articles) {
    private static final Map<String, CommandLanguage> LANGUAGES = Map.of(
            "en", new CommandLanguage(List.of("take"), Set.of("the", "a", "an", "some")),
            "de", new CommandLanguage(List.of("nimm"), Set.of("den", "die", "das", "der", "einen", "eine", "ein", "etwas")),
            "fr", new CommandLanguage(List.of("prends"), Set.of("le", "la", "les", "l", "un", "une", "des", "du")),
            "es", new CommandLanguage(List.of("toma", "coge"), Set.of("el", "la", "los", "las", "un", "una", "unos", "unas")),
            "it", new CommandLanguage(List.of("prendi"), Set.of("il", "lo", "la", "i", "gli", "le", "l", "un", "una", "uno")));

    /** @param shortCode e.g. {@code de} */
    public static Optional<CommandLanguage> of(String shortCode) {
        return Optional.ofNullable(LANGUAGES.get(shortCode));
    }
}
