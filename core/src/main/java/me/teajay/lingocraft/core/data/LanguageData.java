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
        SPEECH_MODEL
        // AUDIO_PACK follows in phase 4
    }

    private static final List<LanguageData> ALL = List.of(
            vosk("en_us", "vosk-model-small-en-us-0.15", "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498", 41_205_931),
            vosk("de_de", "vosk-model-small-de-0.15", "b7e53c90b1f0a38456f4cd62b366ecd58803cd97cd42b06438e2c131713d5e43", 46_499_967),
            vosk("fr_fr", "vosk-model-small-fr-0.22", "cabf6180e177eb9b3a9a9d43a437bd5e549f3a7d09525e5d69a3fed787be12ad", 42_233_323),
            vosk("es_es", "vosk-model-small-es-0.42", "09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f", 39_817_833),
            vosk("it_it", "vosk-model-small-it-0.22", "9ec65e75861d1c6c2e457cccd932705340dcdf233f5b239f00733b4de0bf3267", 49_665_141));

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
