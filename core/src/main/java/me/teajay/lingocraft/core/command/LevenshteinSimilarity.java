package me.teajay.lingocraft.core.command;

/**
 * Edit distance on the letters without spaces, relative to the length of the name. Short names (up to four letters)
 * must be heard exactly, apart from one extra letter at the end such as a plural "s".
 */
public final class LevenshteinSimilarity implements Similarity {
    @Override
    public double score(String heard, String name) {
        String h = TextNormalizer.letters(heard);
        String expected = TextNormalizer.letters(name);
        int distance = TextNormalizer.distance(h, expected);
        if (expected.length() <= 4 && distance > 0 && !(distance == 1 && h.startsWith(expected))) {
            return 0;
        }
        return Math.max(0, 1 - (double) distance / Math.max(expected.length(), 1));
    }
}
