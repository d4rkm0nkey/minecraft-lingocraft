package me.teajay.lingocraft.core.command;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Makes heard text and item names comparable: lower case, no accents, no spaces or punctuation.
 * Speech recognition often splits German compounds ("diamant spitzhacke") or merges words,
 * so the comparison works on letters only.
 */
public final class TextNormalizer {
    private TextNormalizer() {
    }

    /** Lower case, accents removed, only letters and digits kept. */
    public static String letters(String text) {
        String decomposed = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").replaceAll("[^a-z0-9ß]", "");
    }

    /** Lower case words without accents; apostrophes split words ("l'andésite" gives "l andesite"). */
    public static String words(String text) {
        String decomposed = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").replaceAll("[^a-z0-9ß]+", " ").trim();
    }

    /** Levenshtein distance between two strings. */
    public static int distance(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int substitution = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), substitution);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }

    /** Distance relative to the length of {@code expected}: 0 is equal, 1 is completely different. */
    public static double relativeDistance(String heard, String expected) {
        return (double) distance(heard, expected) / Math.max(expected.length(), 1);
    }
}
