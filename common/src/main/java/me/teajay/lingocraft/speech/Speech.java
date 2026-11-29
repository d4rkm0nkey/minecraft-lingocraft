package me.teajay.lingocraft.speech;

import com.k2fsa.sherpa.onnx.GeneratedAudio;
import com.k2fsa.sherpa.onnx.OfflineTts;
import com.k2fsa.sherpa.onnx.OfflineTtsConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig;
import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.audio.GeneratedSounds;
import me.teajay.lingocraft.audio.ItemNameSpeaker;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.core.grammar.SpeakableText;
import me.teajay.lingocraft.data.LanguageDownloads;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * Speaks any text with the Piper voice of a language, through sherpa-onnx (see THIRD_PARTY.md). The voice loads once
 * per language (about half a second), a sentence then takes 60-120 ms. The last sentences stay in memory, so
 * repeated names play at once.
 */
public final class Speech {
    /** Slower than Piper's default, so learners can follow. */
    private static final float LENGTH_SCALE = 1.3f;
    private static final int THREADS = 2;
    private static final int CACHE_SIZE = 200;
    /** Shared eSpeak data of the voices, version 2 has the dictionaries of all five languages. */
    private static final String ESPEAK_DATA = "espeak-ng-data-2";

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "LingoCraft Voice");
        thread.setDaemon(true);
        return thread;
    });
    private static final Map<String, Identifier> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Identifier> eldest) {
            if (size() > CACHE_SIZE) {
                GeneratedSounds.remove(eldest.getValue());
                return true;
            }
            return false;
        }
    };

    private static @Nullable OfflineTts tts;
    private static String ttsLanguage = "";
    private static volatile boolean broken;

    private Speech() {
    }

    /** Whether text in this language can be spoken: the voice is installed and the native library works. */
    public static boolean available(String language) {
        return !broken && voice(language).isPresent();
    }

    /** Speaks the text now, stopping what is playing. Does nothing without a voice. */
    public static void say(String language, String text) {
        sound(language, text).thenAcceptAsync(ItemNameSpeaker::playSound, Minecraft.getInstance()).exceptionally(e -> {
            LingoCraft.LOG.debug("Could not speak '{}'", text, e);
            return null;
        });
    }

    /** The sound of the text, generated on the voice thread or taken from the cache. */
    public static CompletableFuture<Identifier> sound(String language, String text) {
        String speakable = SpeakableText.of(text);
        String key = language + "|" + speakable;
        synchronized (CACHE) {
            Identifier cached = CACHE.get(key);
            if (cached != null) {
                return CompletableFuture.completedFuture(cached);
            }
        }
        Optional<Path> voice = voice(language);
        if (broken || voice.isEmpty() || speakable.isBlank()) {
            return CompletableFuture.failedFuture(new IllegalStateException("No voice for " + language));
        }
        return CompletableFuture.supplyAsync(() -> {
            GeneratedAudio audio = load(language, voice.get()).generate(speakable, 0, 1.0f);
            Identifier id = GeneratedSounds.register(audio.getSamples(), audio.getSampleRate());
            synchronized (CACHE) {
                CACHE.put(key, id);
            }
            return id;
        }, EXECUTOR);
    }

    /**
     * eSpeak is set up once per process, with the data directory of the first voice loaded, and keeps using it for
     * every later voice. So all voices share one copy next to them (every voice ships the dictionaries of all five
     * languages); it stays even if the voice it came from is removed.
     */
    private static Path sharedEspeakData(Path voice) throws IOException {
        Path shared = voice.getParent().resolve(ESPEAK_DATA);
        if (Files.isDirectory(shared)) {
            return shared;
        }
        Path temp = voice.getParent().resolve(".tmp-" + ESPEAK_DATA);
        deleteRecursively(temp);
        Path source = voice.resolve("espeak-ng-data");
        try (Stream<Path> files = Files.walk(source)) {
            for (Path file : files.toList()) {
                Path target = temp.resolve(source.relativize(file).toString());
                if (Files.isDirectory(file)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(file, target);
                }
            }
        }
        Files.move(temp, shared);
        return shared;
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path file : files.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(file);
            }
        }
    }

    private static Optional<Path> voice(String language) {
        return LanguageData.find(language, LanguageData.Kind.VOICE).flatMap(LanguageDownloads::installed);
    }

    /** Runs on the voice thread only. */
    private static OfflineTts load(String language, Path voice) {
        if (tts != null && ttsLanguage.equals(language)) {
            return tts;
        }
        if (tts != null) {
            tts.release();
            tts = null;
        }
        try (Stream<Path> files = Files.list(voice)) {
            Path model = files.filter(file -> file.toString().endsWith(".onnx")).findFirst()
                    .orElseThrow(() -> new IOException("No voice model in " + voice));
            long start = System.nanoTime();
            OfflineTtsConfig config = OfflineTtsConfig.builder()
                    .setModel(OfflineTtsModelConfig.builder()
                            .setVits(OfflineTtsVitsModelConfig.builder()
                                    .setModel(model.toString())
                                    .setTokens(voice.resolve("tokens.txt").toString())
                                    .setDataDir(sharedEspeakData(voice).toString())
                                    .setLengthScale(LENGTH_SCALE)
                                    .build())
                            .setNumThreads(THREADS)
                            .setDebug(false)
                            .build())
                    .build();
            tts = new OfflineTts(config);
            ttsLanguage = language;
            LingoCraft.LOG.info("Voice for {} loaded in {} ms", language, (System.nanoTime() - start) / 1_000_000);
            return tts;
        } catch (IOException | RuntimeException | LinkageError e) {
            // e.g. no native library for this platform; the rest of the mod keeps working
            broken = true;
            LingoCraft.LOG.error("Speech synthesis is not available", e);
            throw new IllegalStateException(e);
        }
    }
}
