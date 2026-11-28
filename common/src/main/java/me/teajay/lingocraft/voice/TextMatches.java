package me.teajay.lingocraft.voice;

import me.teajay.lingocraft.core.command.TextNormalizer;

/** Compares what was heard with the correct sentence, ignoring case, accents and punctuation. */
final class TextMatches {
    private TextMatches() {
    }

    static boolean same(String heard, String correct) {
        return TextNormalizer.letters(heard).equals(TextNormalizer.letters(correct));
    }
}
