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

/**
 * Grammatical gender of the item names in the learned language, from {@code assets/lingocraft/genders/<language>.json}.
 * Resource packs can add or fix entries; later packs win.
 */
public final class Genders {
    private static String language = "";
    private static Map<String, String> genders = Map.of();

    private Genders() {
    }

    static void load(ResourceManager resourceManager, String targetLanguage) {
        Map<String, String> loaded = new HashMap<>();
        Identifier id = LingoCraft.id("genders/" + targetLanguage + ".json");
        for (Resource resource : resourceManager.getResourceStack(id)) {
            try (Reader reader = resource.openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                json.entrySet().forEach(entry -> loaded.put(entry.getKey(), entry.getValue().getAsString()));
            } catch (IOException | JsonParseException | IllegalStateException e) {
                LingoCraft.LOG.warn("Could not read {} from {}", id, resource.sourcePackId(), e);
            }
        }
        language = targetLanguage;
        genders = Map.copyOf(loaded);
    }

    static void clear() {
        language = "";
        genders = Map.of();
    }

    /**
     * The name with its definite article in the learned language, e.g. "el tronco de roble".
     *
     * @param key  translation key of the item name
     * @param name the name in the learned language
     */
    public static Optional<String> withArticle(String key, String name, Articles.Case grammaticalCase) {
        String gender = genders.get(key);
        return gender == null ? Optional.empty() : Articles.withArticle(language, gender, name, grammaticalCase);
    }
}
