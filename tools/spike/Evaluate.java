import me.teajay.lingocraft.core.command.CommandLanguage;
import me.teajay.lingocraft.core.command.CommandMatcher;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Runs the mod's CommandMatcher on the output of Compare.java: right, wrong and rejected items per engine,
 * clean/noisy, with all items (creative) or the 20 inventory items as candidates.
 * Usage: java -cp core/build/classes/java/main Evaluate.java <results dir> <names dir> <language> <engine>...
 */
public class Evaluate {
    public static void main(String[] args) throws Exception {
        Path results = Path.of(args[0]);
        String language = args[2];
        Map<String, String> names = new LinkedHashMap<>();
        for (String line : Files.readAllLines(Path.of(args[1], language + ".tsv"))) {
            String[] p = line.split("\t", 2);
            names.put(p[0], p[1]);
        }
        CommandMatcher matcher = new CommandMatcher(CommandLanguage.of(language.substring(0, 2)).orElseThrow());
        System.out.printf("%-22s %-6s %-9s %6s %6s %8s %8s%n", language, "audio", "items", "right", "wrong", "rejected", "median");
        for (int i = 3; i < args.length; i++) {
            String engine = args[i];
            List<String[]> rows = Files.readAllLines(results.resolve(engine + "." + language + ".tsv")).stream().map(l -> l.split("\t", -1)).toList();
            for (String variant : List.of("clean", "noisy")) {
                for (boolean creative : new boolean[]{true, false}) {
                    int right = 0, wrong = 0, rejected = 0, n = 0;
                    List<Long> times = new java.util.ArrayList<>();
                    for (String[] r : rows) {
                        if (!r[1].equals(variant)) continue;
                        n++;
                        times.add(Long.parseLong(r[3]));
                        Map<String, String> candidates = names;
                        if (!creative) {
                            candidates = new LinkedHashMap<>();
                            for (String key : r[4].split(",")) candidates.put(key, names.get(key));
                        }
                        var result = matcher.match(r[2], candidates);
                        if (result instanceof CommandMatcher.Result.Match<String> m) {
                            if (m.name().equals(names.get(r[0]))) right++; else wrong++;
                        } else {
                            rejected++;
                        }
                    }
                    times.sort(null);
                    System.out.printf(Locale.ROOT, "%-22s %-6s %-9s %5.0f%% %5.0f%% %7.0f%% %6d ms%n", engine, variant, creative ? "all" : "inventory",
                            100.0 * right / n, 100.0 * wrong / n, 100.0 * rejected / n, times.get(times.size() / 2));
                }
            }
        }
    }
}
