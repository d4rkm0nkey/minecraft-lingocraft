package me.teajay.lingocraft.core.command;

import me.teajay.lingocraft.core.config.LingoConfig;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Measures how often the matcher picks the right item, a wrong one, or none, on 1,500 real recognitions:
 * {@code recognitions/<language>.tsv} holds the "take" sentences of the audio packs as the small Vosk models heard
 * them. Candidates are all item names (creative) or 20 items (a survival inventory).
 * <p>
 * Prints a table per similarity measure and threshold; run it after changing the matcher.
 */
class MatcherBenchmarkTest {
    private static final Map<String, Similarity> SIMILARITIES = new LinkedHashMap<>();

    static {
        SIMILARITIES.put("levenshtein", new LevenshteinSimilarity());
        SIMILARITIES.put("trigram", new TrigramSimilarity());
        SIMILARITIES.put("mean", (heard, name) -> (new LevenshteinSimilarity().score(heard, name) + new TrigramSimilarity().score(heard, name)) / 2);
    }

    record Sample(String language, String key, String heard) {
    }

    /** Best and second best (different name) candidate of one sample. */
    record Scores(String expectedName, String bestName, double best, double second) {
        Outcome outcome(double minScore, double minLead) {
            if (best < minScore || best < 1 && best - second < minLead) {
                return Outcome.REJECTED;
            }
            return bestName.equals(expectedName) ? Outcome.RIGHT : Outcome.WRONG;
        }
    }

    enum Outcome { RIGHT, WRONG, REJECTED }

    @Test
    void compareSimilarities() throws IOException {
        for (boolean creative : new boolean[]{true, false}) {
            System.out.println(creative ? "\n== all items (creative)" : "\n== 20 items (survival inventory)");
            for (var similarity : SIMILARITIES.entrySet()) {
                List<Scores> scores = score(similarity.getValue(), creative);
                System.out.printf("-- %s%n   min  lead   right  wrong  rejected%n", similarity.getKey());
                for (double minScore : new double[]{0.4, 0.5, 0.6, 0.65, 0.7, 0.8}) {
                    for (double minLead : new double[]{0.0, 0.05, 0.1}) {
                        int[] counts = new int[3];
                        scores.forEach(s -> counts[s.outcome(minScore, minLead).ordinal()]++);
                        System.out.printf(Locale.ROOT, "   %.2f %.2f  %5.1f%% %5.1f%% %6.1f%%%n", minScore, minLead,
                                100.0 * counts[0] / scores.size(), 100.0 * counts[1] / scores.size(), 100.0 * counts[2] / scores.size());
                    }
                }
            }
        }
    }

    static List<Scores> score(Similarity similarity, boolean creative) throws IOException {
        List<Scores> result = new ArrayList<>();
        Random random = new Random(1);
        for (String language : LingoConfig.SUPPORTED_LANGUAGES) {
            Map<String, String> names = read("/names/" + language + ".tsv");
            List<String> allKeys = new ArrayList<>(names.keySet());
            CommandMatcher matcher = new CommandMatcher(CommandLanguage.of(LingoConfig.shortCode(language)).orElseThrow());
            for (String line : lines("/recognitions/" + language + ".tsv")) {
                String[] parts = line.split("\t", -1);
                String key = parts[0];
                String expected = names.get(key);
                Map<String, String> candidates = names;
                if (!creative) {
                    Collections.shuffle(allKeys, random);
                    candidates = new LinkedHashMap<>();
                    candidates.put(key, expected);
                    for (String other : allKeys.subList(0, 19)) {
                        candidates.put(other, names.get(other));
                    }
                }
                String item = matcher.parse(parts[2]).itemPart();
                String bestName = "";
                double best = 0;
                double second = 0;
                for (String name : candidates.values()) {
                    double score = similarity.score(item, TextNormalizer.words(name));
                    if (score > best) {
                        if (!name.equals(bestName)) {
                            second = best;
                        }
                        best = score;
                        bestName = name;
                    } else if (!name.equals(bestName) && score > second) {
                        second = score;
                    }
                }
                result.add(new Scores(expected, bestName, best, second));
            }
        }
        return result;
    }

    static Map<String, String> read(String resource) throws IOException {
        Map<String, String> map = new LinkedHashMap<>();
        for (String line : lines(resource)) {
            String[] parts = line.split("\t", 2);
            map.put(parts[0], parts[1]);
        }
        return map;
    }

    static List<String> lines(String resource) throws IOException {
        try (InputStream in = MatcherBenchmarkTest.class.getResourceAsStream(resource)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank()).toList();
        }
    }
}
