package me.teajay.lingocraft.core.grammar;

/**
 * Turns a text from the book into something a voice reads naturally: "toma = imperativo de «tomar» (tú)" would be
 * read as "toma igual imperativo …", so signs become pauses and quotes and brackets disappear.
 */
public final class SpeakableText {
    private SpeakableText() {
    }

    public static String of(String text) {
        String result = text
                .replaceAll("\\s*[=:;/]\\s*", ", ")
                .replaceAll("[«»„“”\"<>()\\[\\]{}]", "")
                .replaceAll("\\s*,\\s*,", ",")
                .replaceAll("\\s+", " ")
                .trim();
        return result.replaceAll("^,\\s*|,$", "");
    }
}
