package me.teajay.lingocraft.core.command;

import java.util.HashSet;
import java.util.Set;

/**
 * Trigram similarity like PostgreSQL's pg_trgm: both texts are cut into overlapping three letter pieces and the
 * score is the share of pieces they have in common (Jaccard index).
 * <p>
 * The pieces are taken from the letters without spaces, padded at both ends, so a compound split by the speech
 * recognition ("diamant spitzhacke") still shares almost all pieces with "Diamantspitzhacke".
 */
public final class TrigramSimilarity implements Similarity {
    @Override
    public double score(String heard, String name) {
        Set<String> a = trigrams(heard);
        Set<String> b = trigrams(name);
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        int common = 0;
        for (String trigram : a) {
            if (b.contains(trigram)) {
                common++;
            }
        }
        return (double) common / (a.size() + b.size() - common);
    }

    static Set<String> trigrams(String text) {
        String letters = TextNormalizer.letters(text);
        Set<String> trigrams = new HashSet<>();
        if (letters.isEmpty()) {
            return trigrams;
        }
        String padded = "  " + letters + " ";
        for (int i = 0; i + 3 <= padded.length(); i++) {
            trigrams.add(padded.substring(i, i + 3));
        }
        return trigrams;
    }
}
