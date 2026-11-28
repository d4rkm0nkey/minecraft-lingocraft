package me.teajay.lingocraft.core.command;

/**
 * How similar the heard item words are to an item name: 1 is equal, 0 has nothing in common.
 * Both arguments are normalised by {@link TextNormalizer#words}: lower case words without accents.
 */
@FunctionalInterface
public interface Similarity {
    double score(String heard, String name);
}
