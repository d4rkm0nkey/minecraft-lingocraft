package me.teajay.lingocraft.core.grammar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Puts the definite article before an item name: "der Eichenstamm", "la bûche de chêne", "l'andésite", "lo scudo".
 * <p>
 * Gender codes come from {@code assets/lingocraft/genders/<language>.json}: {@code m}, {@code f}, {@code n},
 * {@code p} (plural), {@code mp}, {@code fp} (plural with gender).
 */
public final class Articles {
    /** Feminine Spanish nouns with a stressed "a" at the start take "el": "el hacha", "el agua". */
    private static final Set<String> ES_EL_FEMININE = Set.of("agua", "alga", "hacha", "arca", "ala", "arpa", "águila", "ancla", "alma", "área", "aula", "hada");
    /** French words with "h aspiré": no elision, "la hache", "le harnais". */
    /** Words after which a German head noun has ended; same list as {@code tools/genders/build.py}. */
    private static final Set<String> DE_BREAKS = Set.of("des", "der", "und", "mit", "aus", "von", "vom", "im", "am", "zum", "zur", "auf");
    private static final Set<String> FR_H_ASPIRE = Set.of("hache", "harnais", "houe", "hurleur", "haut", "hautes", "houx", "hêtre", "hibou");

    private Articles() {
    }

    public enum Case {
        /** Display, e.g. in the tooltip: "der polierte Diorit". */
        NOMINATIVE,
        /** Object of a command: "nimm den polierten Diorit". Same as nominative outside German. */
        ACCUSATIVE
    }

    /**
     * @param language Minecraft language code, e.g. {@code de_de}
     * @param gender   gender code, see class comment
     * @param name     the item name as the game shows it, e.g. "Polierter Diorit"
     * @return the name with article, or empty if the language or gender is unknown
     */
    public static Optional<String> withArticle(String language, String gender, String name, Case grammaticalCase) {
        if (name.isEmpty()) {
            return Optional.empty();
        }
        return switch (language) {
            case "de_de" -> german(gender, name, grammaticalCase);
            case "fr_fr" -> french(gender, lowerFirst(name));
            case "es_es" -> spanish(gender, lowerFirst(name));
            case "it_it" -> italian(gender, lowerFirst(name));
            case "en_us" -> Optional.of("the " + name);
            default -> Optional.empty();
        };
    }

    private static Optional<String> german(String gender, String name, Case grammaticalCase) {
        boolean accusative = grammaticalCase == Case.ACCUSATIVE;
        String article;
        switch (gender) {
            case "m" -> article = accusative ? "den" : "der";
            case "f" -> article = "die";
            case "n" -> article = "das";
            case "p" -> article = "die";
            default -> {
                return Optional.empty();
            }
        }
        // names use strong adjective endings ("Polierter Diorit"); after the article they become weak ("der polierte Diorit")
        String weakEnding = gender.equals("p") || gender.equals("m") && accusative ? "en" : "e";
        String strongEnding = switch (gender) {
            case "m" -> "er";
            case "n" -> "es";
            default -> "e";
        };
        List<String> words = new ArrayList<>(Arrays.asList(name.split(" ")));
        int head = germanHead(words);
        for (int i = 0; i < head; i++) {
            String word = words.get(i);
            if (word.length() > strongEnding.length() + 1 && word.endsWith(strongEnding)) {
                String stem = word.substring(0, word.length() - strongEnding.length());
                words.set(i, lowerFirst(stem + weakEnding));
            }
        }
        return Optional.of(article + " " + String.join(" ", words));
    }

    /** Index of the head noun: the last word before "des", "und" and the like ("Herz des Meeres" -> "Herz"). */
    private static int germanHead(List<String> words) {
        for (int i = 1; i < words.size(); i++) {
            if (DE_BREAKS.contains(words.get(i))) {
                return i - 1;
            }
        }
        return words.size() - 1;
    }

    private static Optional<String> french(String gender, String name) {
        return switch (gender) {
            case "m", "f" -> Optional.of(elides(name) ? "l'" + name : (gender.equals("m") ? "le " : "la ") + name);
            case "p", "mp", "fp" -> Optional.of("les " + name);
            default -> Optional.empty();
        };
    }

    private static boolean elides(String name) {
        String first = firstWord(name);
        if (first.isEmpty()) {
            return false;
        }
        char c = Character.toLowerCase(stripAccent(first.charAt(0)));
        if (c == 'h') {
            return !FR_H_ASPIRE.contains(first);
        }
        return "aeiouy".indexOf(c) >= 0;
    }

    private static Optional<String> spanish(String gender, String name) {
        return switch (gender) {
            case "m" -> Optional.of("el " + name);
            case "f" -> Optional.of((ES_EL_FEMININE.contains(firstWord(name)) ? "el " : "la ") + name);
            case "mp", "p" -> Optional.of("los " + name);
            case "fp" -> Optional.of("las " + name);
            default -> Optional.empty();
        };
    }

    private static Optional<String> italian(String gender, String name) {
        String first = firstWord(name);
        boolean vowel = !first.isEmpty() && "aeiou".indexOf(Character.toLowerCase(stripAccent(first.charAt(0)))) >= 0;
        boolean impure = impureConsonant(first);
        return switch (gender) {
            case "m" -> Optional.of(vowel ? "l'" + name : (impure ? "lo " : "il ") + name);
            case "f" -> Optional.of(vowel ? "l'" + name : "la " + name);
            case "mp", "p" -> Optional.of((vowel || impure ? "gli " : "i ") + name);
            case "fp" -> Optional.of("le " + name);
            default -> Optional.empty();
        };
    }

    /** s + consonant, z, gn, ps, pn, x, y: "lo scudo", "lo zucchero", "gli stivali". */
    private static boolean impureConsonant(String word) {
        if (word.length() < 2) {
            return word.startsWith("z") || word.startsWith("x") || word.startsWith("y");
        }
        char a = word.charAt(0);
        char b = word.charAt(1);
        return a == 's' && "aeiou".indexOf(b) < 0
                || a == 'z' || a == 'x' || a == 'y'
                || a == 'g' && b == 'n'
                || a == 'p' && (b == 's' || b == 'n');
    }

    private static String firstWord(String name) {
        int end = 0;
        while (end < name.length() && Character.isLetter(name.charAt(end))) {
            end++;
        }
        return name.substring(0, end).toLowerCase(Locale.ROOT);
    }

    private static char stripAccent(char c) {
        String decomposed = java.text.Normalizer.normalize(String.valueOf(c), java.text.Normalizer.Form.NFD);
        return decomposed.charAt(0);
    }

    /** "Bûche de chêne" -> "bûche de chêne", but "TNT" stays. */
    private static String lowerFirst(String name) {
        if (name.length() > 1 && Character.isUpperCase(name.charAt(1))) {
            return name;
        }
        return name.isEmpty() ? name : Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
}
