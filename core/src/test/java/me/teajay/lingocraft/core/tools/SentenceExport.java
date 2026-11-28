package me.teajay.lingocraft.core.tools;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import me.teajay.lingocraft.core.command.CommandLanguage;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.grammar.Articles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * Writes the "take" sentence for every item name, e.g. {@code block.minecraft.oak_log<TAB>nimm den Eichenstamm}, as
 * input for {@code tools/audio-pack/generate.py --sentences}. Uses the same article rules as the game.
 * <p>
 * Arguments: directory with the Minecraft language files, directory with the gender files, output directory.
 */
public final class SentenceExport {
    private SentenceExport() {
    }

    public static void main(String[] args) throws IOException {
        Path langDir = Path.of(args[0]);
        Path genderDir = Path.of(args[1]);
        Path out = Path.of(args[2]);
        Files.createDirectories(out);
        for (String language : LingoConfig.SUPPORTED_LANGUAGES) {
            Map<String, String> names = read(langDir.resolve(language + ".json"));
            Path genderFile = genderDir.resolve(language + ".json");
            Map<String, String> genders = Files.exists(genderFile) ? read(genderFile) : Map.of();
            String verb = CommandLanguage.of(LingoConfig.shortCode(language)).orElseThrow().takeVerbs().getFirst();
            StringBuilder lines = new StringBuilder();
            int count = 0;
            for (Map.Entry<String, String> entry : new TreeMap<>(names).entrySet()) {
                String key = entry.getKey();
                if (!key.matches("(item|block)\\.minecraft\\.[a-z0-9_]+") || entry.getValue().contains("%")) {
                    continue;
                }
                String gender = language.equals("en_us") ? "m" : genders.get(key);
                if (gender == null) {
                    continue;
                }
                var object = Articles.withArticle(language, gender, entry.getValue(), Articles.Case.ACCUSATIVE);
                if (object.isPresent()) {
                    lines.append(key).append('\t').append(verb).append(' ').append(object.get()).append('\n');
                    count++;
                }
            }
            Files.writeString(out.resolve(language + ".tsv"), lines);
            System.out.println(language + ": " + count + " sentences");
        }
    }

    private static Map<String, String> read(Path file) throws IOException {
        return new Gson().fromJson(Files.readString(file), new TypeToken<Map<String, String>>() { }.getType());
    }
}
