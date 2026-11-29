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
    static final String VOICE_BASE = "https://github.com/d4rkm0nkey/minecraft-lingocraft/releases/download/voices-1/";

    private static final List<LanguageData> ALL = List.of(
            vosk("en_us", "vosk-model-small-en-us-0.15", "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498", 41_205_931),
            vosk("de_de", "vosk-model-small-de-0.15", "b7e53c90b1f0a38456f4cd62b366ecd58803cd97cd42b06438e2c131713d5e43", 46_499_967),
            vosk("fr_fr", "vosk-model-small-fr-0.22", "cabf6180e177eb9b3a9a9d43a437bd5e549f3a7d09525e5d69a3fed787be12ad", 42_233_323),
            vosk("es_es", "vosk-model-small-es-0.42", "09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f", 39_817_833),
            vosk("it_it", "vosk-model-small-it-0.22", "9ec65e75861d1c6c2e457cccd932705340dcdf233f5b239f00733b4de0bf3267", 49_665_141),
            // built by tools/voices/build.sh, published as release assets
            voice("en_us", "93c3d825bdf8cd4a2d6ee09d64fed67b85d61bbb029254a62ffbcba3b8b7aea6", 58_938_185),
            voice("de_de", "f42855f3d62598ec508caf63ad47d5518cb92d2e15312381403ceecb37f431b7", 58_861_450),
            voice("fr_fr", "7bd6d7ef60d8bf9c617e8db23e8d9506bffd286dba87827a70212b91ab444b18", 58_857_060),
            voice("es_es", "f7825005018fa9e03469c8e1e8b629a839478b657b4bc6808e423464dd1b37fd", 58_813_289),
            voice("it_it", "c0f800bdcae205cddcb42ef7e42fc15b5c8b6d71d66e1b474b62d514edc61a99", 58_895_382));

    private static LanguageData voice(String language, String sha256, long size) {
        String id = "lingocraft-voice-" + language + "-1";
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
