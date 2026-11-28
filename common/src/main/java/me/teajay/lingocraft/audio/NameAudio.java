package me.teajay.lingocraft.audio;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.data.LanguageDownloads;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Maps item names to sounds and back. Minecraft asks the sound buffer library for
 * {@code lingocraft:sounds/names/<language>/<translation key>.ogg}; {@code SoundBufferLibraryMixin} answers from the
 * installed audio pack instead of the resource packs. The language is part of the id, so switching the learned
 * language never plays a cached name of the old one.
 */
public final class NameAudio {
    private static final String PREFIX = "names/";
    private static final String FILE_PREFIX = "sounds/" + PREFIX;
    private static final Pattern SAFE = Pattern.compile("[a-z0-9_.]+");

    private NameAudio() {
    }

    /** The sound id for a name, e.g. {@code lingocraft:names/de_de/block.minecraft.oak_log}. */
    public static Identifier soundId(String language, String key) {
        return LingoCraft.id(PREFIX + language + "/" + key);
    }

    /** Whether the audio pack of the language has this name. */
    public static boolean has(String language, String key) {
        return file(language, key).filter(Files::isRegularFile).isPresent();
    }

    public static boolean isNameSound(Identifier resource) {
        return resource.getNamespace().equals(LingoCraft.MOD_ID) && resource.getPath().startsWith(FILE_PREFIX);
    }

    /** @param resource the file location from {@code Sound#getPath()} */
    public static InputStream open(Identifier resource) throws IOException {
        String rest = resource.getPath().substring(FILE_PREFIX.length());
        int slash = rest.indexOf('/');
        if (slash < 0 || !rest.endsWith(".ogg")) {
            throw new IOException("Not a name sound: " + resource);
        }
        String language = rest.substring(0, slash);
        String key = rest.substring(slash + 1, rest.length() - ".ogg".length());
        Path file = file(language, key).orElseThrow(() -> new IOException("No audio pack for " + language));
        return Files.newInputStream(file);
    }

    private static Optional<Path> file(String language, String key) {
        if (!SAFE.matcher(language).matches() || !SAFE.matcher(key).matches() || key.contains("..")) {
            return Optional.empty();
        }
        return LanguageData.find(language, LanguageData.Kind.AUDIO_PACK)
                .flatMap(LanguageDownloads::installed)
                .map(dir -> dir.resolve(key + ".ogg"));
    }
}
