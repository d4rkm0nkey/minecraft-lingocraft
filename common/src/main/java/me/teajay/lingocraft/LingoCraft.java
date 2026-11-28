package me.teajay.lingocraft;

import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.platform.Services;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Loader independent entry point. The mod is client only; the fabric and neoforge client entry points delegate here.
 */
public final class LingoCraft {
    public static final String MOD_ID = "lingocraft";
    public static final String MOD_NAME = "LingoCraft";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    private static LingoConfig config = new LingoConfig();

    private LingoCraft() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void initClient() {
        LOG.info("{} loaded on {} ({})", MOD_NAME, Services.PLATFORM.getPlatformName(), Services.PLATFORM.getEnvironmentName());
        config = LingoConfig.load(configFile());
        if (config.isConfigured()) {
            LOG.info("Learning {} with {} as native language", config.targetLanguage, config.nativeLanguage);
        } else {
            LOG.info("No languages configured yet");
        }
    }

    public static LingoConfig config() {
        return config;
    }

    /** Stores a new config. The languages take effect with the next resource reload. */
    public static void setConfig(LingoConfig newConfig) {
        config = newConfig;
        try {
            newConfig.save(configFile());
        } catch (IOException e) {
            LOG.error("Could not save {}", configFile(), e);
        }
    }

    /** Saves changes made to {@link #config()}. */
    public static void saveConfig() {
        setConfig(config);
    }

    private static Path configFile() {
        return Services.PLATFORM.getConfigDir().resolve(MOD_ID + ".json");
    }
}
