package me.teajay.lingocraft.lang;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.config.LingoConfig;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Holds the native and the learned language and installs the {@link DualLanguage}.
 * Runs after every language reload of the game (see {@code LanguageManagerMixin}).
 */
public final class LingoLanguages {
    private static Language nativeLanguage;
    private static Language targetLanguage;

    private LingoLanguages() {
    }

    public static void onLanguageReload(ResourceManager resourceManager) {
        LingoConfig config = LingoCraft.config();
        if (!config.isConfigured()) {
            nativeLanguage = null;
            targetLanguage = null;
            Genders.clear();
            return;
        }
        Language game = Language.getInstance();
        if (game instanceof DualLanguage dual) {
            game = dual.game();
        }
        nativeLanguage = load(resourceManager, config.nativeLanguage);
        targetLanguage = load(resourceManager, config.targetLanguage);
        Genders.load(resourceManager, config.targetLanguage, config.nativeLanguage);
        Set<String> keys = nameKeys();
        Language.inject(new DualLanguage(game, targetLanguage, keys));
        LingoCraft.LOG.info("Item names in {} ({} names), tooltips in {}", config.targetLanguage, keys.size(), config.nativeLanguage);
    }

    private static Language load(ResourceManager resourceManager, String code) {
        // like vanilla: en_us below the language, so missing keys fall back to English
        List<String> stack = code.equals("en_us") ? List.of("en_us") : List.of("en_us", code);
        return ClientLanguage.loadFrom(resourceManager, stack, false);
    }

    /** Name keys of all registered items and blocks, mods included. */
    private static Set<String> nameKeys() {
        Set<String> keys = new HashSet<>();
        BuiltInRegistries.ITEM.forEach(item -> keys.add(item.getDescriptionId()));
        BuiltInRegistries.BLOCK.forEach(block -> keys.add(block.getDescriptionId()));
        return Set.copyOf(keys);
    }

    /** The native language, or null if the mod is not configured. */
    public static Language nativeLanguage() {
        return nativeLanguage;
    }

    /** The learned language, or null if the mod is not configured. */
    public static Language targetLanguage() {
        return targetLanguage;
    }
}
