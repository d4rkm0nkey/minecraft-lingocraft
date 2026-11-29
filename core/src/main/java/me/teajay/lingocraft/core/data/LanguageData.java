package me.teajay.lingocraft.core.data;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/**
 * A download the mod needs for a learned language, e.g. a speech recognition model.
 *
 * @param language  Minecraft language code, e.g. {@code de_de}
 * @param kind      what the download is for
 * @param id        name of the directory the archive unpacks to, e.g. {@code vosk-model-small-de-0.15}
 * @param url       where to get the zip archive
 * @param sha256    expected SHA-256 of the archive, lower case hex
 * @param size      size of the archive in bytes, for the progress bar
 */
public record LanguageData(String language, Kind kind, String id, URI url, String sha256, long size) {
    public enum Kind {
        /** Vosk model for voice commands. */
        SPEECH_MODEL,
        /** Piper voice for speech synthesis at runtime, built by {@code tools/voices/build.sh}. */
        VOICE
    }

    /** Where the voices are published, as GitHub release assets. */
    static final String VOICE_BASE = "https://github.com/d4rkm0nkey/minecraft-lingocraft/releases/download/voices-2/";

    private static final List<LanguageData> ALL = List.of(
            vosk("en_us", "vosk-model-small-en-us-0.15", "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498", 41_205_931),
            vosk("de_de", "vosk-model-small-de-0.15", "b7e53c90b1f0a38456f4cd62b366ecd58803cd97cd42b06438e2c131713d5e43", 46_499_967),
            vosk("fr_fr", "vosk-model-small-fr-0.22", "cabf6180e177eb9b3a9a9d43a437bd5e549f3a7d09525e5d69a3fed787be12ad", 42_233_323),
            vosk("es_es", "vosk-model-small-es-0.42", "09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f", 39_817_833),
            vosk("it_it", "vosk-model-small-it-0.22", "9ec65e75861d1c6c2e457cccd932705340dcdf233f5b239f00733b4de0bf3267", 49_665_141),
            // built by tools/voices/build.sh, published as release assets
            voice("en_us", "c203852a7307e6ab1eef94761f08197f1a95fd48a8f1f2434b4340b4bef8975a", 59_123_824),
            voice("de_de", "a6b84e0179df0e2cd2de65f068747a6aa553dd09d82070dde3c9b70b8bd77173", 59_117_188),
            voice("fr_fr", "f4b0b5b592bfc3f8e39700c6a92afe64a90b62f88af042e285e6663ad010849d", 59_116_331),
            voice("es_es", "e6be4aa4a258e5c3199e49537cb419f42a21f894286d97e2b6ad26c053e2f202", 59_082_436),
            voice("it_it", "c48b73662b8890501b2e50e6ea75263dfbef78b24c56cee61760686c9cb92784", 59_092_739));

    private static LanguageData voice(String language, String sha256, long size) {
        String id = "lingocraft-voice-" + language + "-2";
        return new LanguageData(language, Kind.VOICE, id, URI.create(VOICE_BASE + id + ".zip"), sha256, size);
    }

    private static LanguageData vosk(String language, String id, String sha256, long size) {
        return new LanguageData(language, Kind.SPEECH_MODEL, id, URI.create("https://alphacephei.com/vosk/models/" + id + ".zip"), sha256, size);
    }

    /** Everything a learned language needs. */
    public static List<LanguageData> forLanguage(String language) {
        return ALL.stream().filter(data -> data.language.equals(language)).toList();
    }

    public static Optional<LanguageData> find(String language, Kind kind) {
        return ALL.stream().filter(data -> data.language.equals(language) && data.kind == kind).findFirst();
    }
}
