package me.teajay.lingocraft.core.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Turns the text heard by the speech recognition into a "take" command.
 * <p>
 * The small offline speech models do not know most item names (German compounds in particular), so the text is
 * recognised freely and the item is found by comparing letters with the candidate names. The verb is matched
 * loosely as well: the German model often hears "neben" instead of "nimm".
 */
public final class CommandMatcher {
    /** Above this relative distance the item counts as not understood. */
    static final double MAX_ITEM_DISTANCE = 0.5;
    /** Above this relative distance the first word is not taken as the verb. */
    static final double MAX_VERB_DISTANCE = 0.6;

    private final CommandLanguage language;

    public CommandMatcher(CommandLanguage language) {
        this.language = language;
    }

    /**
     * @param heard      text from the speech recognition
     * @param candidates item id to item name in the learned language, e.g. the items in the inventory
     * @return the best item, or empty if nothing is close enough
     */
    public <K> Optional<Match<K>> match(String heard, Map<K, String> candidates) {
        List<String> words = new ArrayList<>(Arrays.asList(TextNormalizer.words(heard).split(" ")));
        words.removeIf(String::isEmpty);
        boolean verbHeard = !words.isEmpty() && isVerb(words.getFirst());
        if (!words.isEmpty()) {
            // the first word is the verb, even if it was misheard; a lone item name has no verb
            if (verbHeard || words.size() > 1) {
                words.removeFirst();
            }
        }
        while (!words.isEmpty() && language.articles().contains(words.getFirst())) {
            words.removeFirst();
        }
        String itemPart = TextNormalizer.letters(String.join("", words));
        if (itemPart.isEmpty()) {
            return Optional.empty();
        }

        K bestKey = null;
        String bestName = null;
        double bestDistance = Double.MAX_VALUE;
        for (Map.Entry<K, String> candidate : candidates.entrySet()) {
            double distance = TextNormalizer.relativeDistance(itemPart, TextNormalizer.letters(candidate.getValue()));
            if (distance < bestDistance) {
                bestDistance = distance;
                bestKey = candidate.getKey();
                bestName = candidate.getValue();
            }
        }
        if (bestKey == null || bestDistance > MAX_ITEM_DISTANCE) {
            return Optional.empty();
        }
        return Optional.of(new Match<>(bestKey, bestName, bestDistance, verbHeard));
    }

    private boolean isVerb(String word) {
        String letters = TextNormalizer.letters(word);
        return language.takeVerbs().stream()
                .anyMatch(verb -> TextNormalizer.relativeDistance(letters, verb) <= MAX_VERB_DISTANCE);
    }

    /**
     * @param distance  0 is a perfect match
     * @param verbHeard false if the first word did not sound like the verb, useful as feedback for the player
     */
    public record Match<K>(K item, String name, double distance, boolean verbHeard) {
    }
}
