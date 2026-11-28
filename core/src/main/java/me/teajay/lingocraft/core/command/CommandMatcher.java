package me.teajay.lingocraft.core.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Turns the text heard by the speech recognition into a "take" command.
 * <p>
 * The small offline speech models do not know most item names (German compounds in particular), so the text is
 * recognised freely and the item is found by comparing letters with the candidate names. The verb is matched
 * loosely as well: the German model often hears "neben" instead of "nimm".
 * <p>
 * Guessing wrong is worse than asking again, so the item must be similar enough ({@link #MIN_SCORE}) and clearly more
 * similar than any other item ({@link #MIN_LEAD}); otherwise the result is {@link Result.Unclear}.
 */
public final class CommandMatcher {
    /** Below this similarity the item counts as not understood. */
    static final double MIN_SCORE = 0.65;
    /** The best item must score this much higher than the next different one, unless it matches exactly. */
    static final double MIN_LEAD = 0.1;
    /** Above this relative distance the first word is not taken as the verb. */
    static final double MAX_VERB_DISTANCE = 0.6;
    /** Longest number phrase in words ("treinta y dos"). */
    private static final int MAX_NUMBER_WORDS = 3;

    private final CommandLanguage language;
    private final Similarity similarity;
    private final double minScore;
    private final double minLead;

    public CommandMatcher(CommandLanguage language) {
        this(language, new LevenshteinSimilarity(), MIN_SCORE, MIN_LEAD);
    }

    /** For comparing similarity measures and thresholds, see {@code MatcherBenchmarkTest}. */
    CommandMatcher(CommandLanguage language, Similarity similarity, double minScore, double minLead) {
        this.language = language;
        this.similarity = similarity;
        this.minScore = minScore;
        this.minLead = minLead;
    }

    /**
     * @param heard      text from the speech recognition
     * @param candidates item to item name in the learned language, e.g. the items in the inventory
     */
    public <K> Result<K> match(String heard, Map<K, String> candidates) {
        Parsed parsed = parse(heard);
        String itemPart = parsed.itemPart();
        boolean verbHeard = parsed.verbHeard();
        OptionalInt quantity = parsed.quantity();
        if (TextNormalizer.letters(itemPart).isEmpty()) {
            return new Result.NotUnderstood<>();
        }

        Scored<K> best = null;
        Scored<K> second = null;
        for (Map.Entry<K, String> candidate : candidates.entrySet()) {
            Scored<K> scored = new Scored<>(candidate.getKey(), candidate.getValue(),
                    similarity.score(itemPart, TextNormalizer.words(candidate.getValue())));
            if (best == null || scored.score > best.score) {
                if (best != null && !best.name.equals(scored.name)) {
                    second = best;
                }
                best = scored;
            } else if (!scored.name.equals(best.name) && (second == null || scored.score > second.score)) {
                second = scored;
            }
        }
        if (best == null || best.score < minScore) {
            return new Result.NotUnderstood<>();
        }
        if (best.score < 1 && second != null && best.score - second.score < minLead) {
            return new Result.Unclear<>(best.name, second.name);
        }
        return new Result.Match<>(best.key, best.name, best.score, verbHeard, quantity);
    }

    /** Removes a leading number word ("dos", "una", "sixty four") and returns its value. */
    private OptionalInt takeQuantity(List<String> words) {
        for (int length = Math.min(MAX_NUMBER_WORDS, words.size()); length >= 1; length--) {
            Integer value = language.numbers().get(String.join(" ", words.subList(0, length)));
            if (value != null) {
                words.subList(0, length).clear();
                return OptionalInt.of(value);
            }
        }
        if (!words.isEmpty() && words.getFirst().matches("\\d{1,2}")) {
            return OptionalInt.of(Integer.parseInt(words.removeFirst()));
        }
        return OptionalInt.empty();
    }

    /** Splits the heard text into verb, amount and the words naming the item. */
    Parsed parse(String heard) {
        List<String> words = new ArrayList<>(Arrays.asList(TextNormalizer.words(heard).split(" ")));
        words.removeIf(String::isEmpty);
        splitVerb(words);
        boolean verbHeard = !words.isEmpty() && isVerb(words.getFirst());
        // the first word is the verb, even if it was misheard; a lone item name has no verb
        if (verbHeard || words.size() > 1) {
            words.removeFirst();
        }
        OptionalInt quantity = takeQuantity(words);
        while (!words.isEmpty() && language.articles().contains(words.getFirst())) {
            words.removeFirst();
        }
        return new Parsed(String.join(" ", words), verbHeard, quantity);
    }

    record Parsed(String itemPart, boolean verbHeard, OptionalInt quantity) {
    }

    /** The recognition sometimes glues the verb to the next word ("tomados antorchas"); split it again. */
    private void splitVerb(List<String> words) {
        if (words.isEmpty()) {
            return;
        }
        String first = words.getFirst();
        for (String verb : language.takeVerbs()) {
            String rest = first.length() > verb.length() && first.startsWith(verb) ? first.substring(verb.length()) : "";
            if (!rest.isEmpty() && (language.numbers().containsKey(rest) || language.articles().contains(rest))) {
                words.set(0, verb);
                words.add(1, rest);
                return;
            }
        }
    }

    private boolean isVerb(String word) {
        String letters = TextNormalizer.letters(word);
        return language.takeVerbs().stream()
                .anyMatch(verb -> TextNormalizer.relativeDistance(letters, verb) <= MAX_VERB_DISTANCE);
    }

    private record Scored<K>(K key, String name, double score) {
    }

    /** What the heard text means. */
    public sealed interface Result<K> {
        /** Nothing close enough to an item name. */
        record NotUnderstood<K>() implements Result<K> {
        }

        /** Two different items are about equally close; the player should say it again. */
        record Unclear<K>(String first, String second) implements Result<K> {
        }

        /**
         * @param score     similarity, 1 is a perfect match
         * @param verbHeard false if the first word did not sound like the verb, useful as feedback for the player
         * @param quantity  the amount said ("dos", "una"), empty for the whole stack
         */
        record Match<K>(K item, String name, double score, boolean verbHeard, OptionalInt quantity) implements Result<K> {
        }
    }
}
