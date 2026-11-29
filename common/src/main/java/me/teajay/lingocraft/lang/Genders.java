package me.teajay.lingocraft.lang;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.grammar.Articles;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

/**
 * Grammatical gender of the item names in the learned and the native language, from
 * {@code assets/lingocraft/genders/<language>.json}. Resource packs can add or fix entries; later packs win.
 */
public final class Genders {
    private static Map<String, Map<String, String>> byLanguage = Map.of();

    private Genders() {
    }

    static void load(ResourceManager resourceManager, String... languages) {
        Map<String, Map<String, String>> loaded = new HashMap<>();
        for (String language : languages) {
            loaded.put(language, load(resourceManager, language));
        }
        byLanguage = Map.copyOf(loaded);
    }

    private static Map<String, String> load(ResourceManager resourceManager, String language) {
        Map<String, String> loaded = new HashMap<>();
        Identifier id = LingoCraft.id("genders/" + language + ".json");
        for (Resource resource : resourceManager.getResourceStack(id)) {
            try (Reader reader = resource.openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                json.entrySet().forEach(entry -> loaded.put(entry.getKey(), entry.getValue().getAsString()));
            } catch (IOException | JsonParseException | IllegalStateException e) {
                LingoCraft.LOG.warn("Could not read {} from {}", id, resource.sourcePackId(), e);
            }
        }
        return Map.copyOf(loaded);
    }

    static void clear() {
        byLanguage = Map.of();
    }

    /** The gender code of an item name, or null if unknown; English has none. */
    public static @Nullable String gender(String language, String key) {
        return byLanguage.getOrDefault(language, Map.of()).get(key);
    }

    /**
     * The name with its definite article, e.g. "el tronco de roble".
     *
     * @param language Minecraft language code, the learned or the native language
     * @param key      translation key of the item name
     * @param name     the name in that language
     */
    public static Optional<String> withArticle(String language, String key, String name, Articles.Case grammaticalCase) {
        // English has no gender file, every name takes "the"
        String gender = language.equals("en_us") ? "m" : byLanguage.getOrDefault(language, Map.of()).get(key);
        return gender == null ? Optional.empty() : Articles.withArticle(language, gender, name, grammaticalCase);
    }
}
