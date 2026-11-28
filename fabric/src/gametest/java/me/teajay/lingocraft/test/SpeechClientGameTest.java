package me.teajay.lingocraft.test;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.command.CommandLanguage;
import me.teajay.lingocraft.core.command.CommandMatcher;
import me.teajay.lingocraft.speech.SpeechRecognizer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/**
 * Phase 0 spike: Vosk loads its native library inside the running game and recognises a spoken command.
 * <p>
 * Needs a Vosk model and a 16 kHz mono WAV file, given by the environment variable {@code LINGOCRAFT_SPIKE_DIR}
 * ({@code models/vosk-model-small-de-0.15} and {@code tts2/de-01.wav} below it). Without it the test is skipped,
 * the model is too large for the repository.
 */
public class SpeechClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        String spikeDir = System.getenv("LINGOCRAFT_SPIKE_DIR");
        if (spikeDir == null) {
            LingoCraft.LOG.warn("SpeechClientGameTest skipped, LINGOCRAFT_SPIKE_DIR is not set");
            return;
        }
        Path dir = Path.of(spikeDir);
        try (SpeechRecognizer recognizer = new SpeechRecognizer(dir.resolve("models/vosk-model-small-de-0.15"))) {
            byte[] pcm;
            try (AudioInputStream in = AudioSystem.getAudioInputStream(dir.resolve("tts2/de-01.wav").toFile())) {
                pcm = in.readAllBytes();
            }
            long start = System.nanoTime();
            String heard = recognizer.recognize(pcm);
            long millis = (System.nanoTime() - start) / 1_000_000;
            LingoCraft.LOG.info("Speech spike: heard '{}' in {} ms", heard, millis);

            var match = new CommandMatcher(CommandLanguage.of("de").orElseThrow())
                    .match(heard, Map.of("werkbank", "Werkbank", "bruchstein", "Bruchstein", "brot", "Brot"));
            if (!(match instanceof CommandMatcher.Result.Match<String> found) || !found.item().equals("werkbank")) {
                throw new AssertionError("Expected 'nimm die Werkbank', heard '" + heard + "', matched " + match);
            }
        } catch (IOException | UnsupportedAudioFileException e) {
            throw new AssertionError("Speech recognition failed", e);
        }
    }
}
