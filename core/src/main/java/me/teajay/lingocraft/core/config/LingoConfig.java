package me.teajay.lingocraft.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * The player's language choice. Stored as {@code config/lingocraft.json}.
 * <p>
 * Language codes are Minecraft language codes such as {@code de_de}. As long as {@link #isConfigured()} is false,
 * the mod changes nothing and asks the player on the title screen.
 */
public final class LingoConfig {
    /** Languages with item name audio and voice command support. */
    public static final List<String> SUPPORTED_LANGUAGES = List.of("en_us", "de_de", "fr_fr", "es_es", "it_it");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** The language the player already speaks, used for the second tooltip line. */
    public String nativeLanguage;
    /** The language the player learns, used for item names, read aloud and voice commands. */
    public String targetLanguage;
    /** Read the name of the selected item aloud. Null in configs written before the option existed: on. */
    public Boolean speakItemNames = true;
    /**
     * Keep every voice command and practice recording as WAV with what was heard and what the mod did
     * ({@code .minecraft/lingocraft/voice-log*}), to tune the recognition with real voices. Off by default: it stores
     * the player's voice, on their computer only.
     */
    public boolean logVoiceCommands;
    /** The command book in the inventory stays open like the recipe book. */
    public boolean commandBookOpen;

    public LingoConfig() {
    }

    public LingoConfig(String nativeLanguage, String targetLanguage) {
        this.nativeLanguage = nativeLanguage;
        this.targetLanguage = targetLanguage;
    }

    public boolean speakItemNames() {
        return speakItemNames == null || speakItemNames;
    }

    public boolean isConfigured() {
        // List.of(...).contains(null) throws, so check for null first
        return nativeLanguage != null && targetLanguage != null
                && SUPPORTED_LANGUAGES.contains(nativeLanguage) && SUPPORTED_LANGUAGES.contains(targetLanguage)
                && !nativeLanguage.equals(targetLanguage);
    }

    /** Short code for voice data, e.g. {@code de} for {@code de_de}. */
    public static String shortCode(String languageCode) {
        int index = languageCode.indexOf('_');
        return index < 0 ? languageCode : languageCode.substring(0, index);
    }

    /** Reads the config; a missing or broken file gives an unconfigured config. */
    public static LingoConfig load(Path file) {
        if (!Files.isRegularFile(file)) {
            return new LingoConfig();
        }
        try {
            LingoConfig config = GSON.fromJson(Files.readString(file), LingoConfig.class);
            return config == null ? new LingoConfig() : config;
        } catch (IOException | JsonParseException e) {
            return new LingoConfig();
        }
    }

    public void save(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, GSON.toJson(this));
    }
}
