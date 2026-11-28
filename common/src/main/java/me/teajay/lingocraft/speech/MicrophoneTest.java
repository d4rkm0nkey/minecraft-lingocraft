package me.teajay.lingocraft.speech;

import me.teajay.lingocraft.LingoCraft;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Records a few seconds from the microphone and reports how loud it was and, if a speech model is installed,
 * what was understood. Used by the setup screen.
 */
public final class MicrophoneTest {
    /** Below this peak level the recording counts as silence: no microphone or no permission (macOS). */
    public static final double SILENCE = 0.02;

    private MicrophoneTest() {
    }

    /**
     * @param seconds  recording length
     * @param modelDir speech model to recognise the recording with, or empty to only measure the level
     */
    public static CompletableFuture<Result> run(int seconds, Optional<Path> modelDir) {
        return CompletableFuture.supplyAsync(() -> {
            byte[] pcm;
            try {
                pcm = record(seconds);
            } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
                LingoCraft.LOG.warn("No microphone available", e);
                return new Result(false, 0, "");
            }
            double level = peak(pcm);
            String text = "";
            if (modelDir.isPresent() && level >= SILENCE) {
                try (SpeechRecognizer recognizer = new SpeechRecognizer(modelDir.get())) {
                    text = recognizer.recognize(pcm);
                } catch (IOException | RuntimeException | LinkageError e) {
                    LingoCraft.LOG.error("Speech recognition failed", e);
                }
            }
            return new Result(true, level, text);
        });
    }

    private static byte[] record(int seconds) throws LineUnavailableException {
        AudioFormat format = new AudioFormat(SpeechRecognizer.SAMPLE_RATE, 16, 1, true, false);
        TargetDataLine line = AudioSystem.getTargetDataLine(format);
        line.open(format);
        line.start();
        try {
            byte[] pcm = new byte[(int) SpeechRecognizer.SAMPLE_RATE * 2 * seconds];
            int read = 0;
            while (read < pcm.length) {
                int n = line.read(pcm, read, pcm.length - read);
                if (n <= 0) {
                    break;
                }
                read += n;
            }
            return pcm;
        } finally {
            line.stop();
            line.close();
        }
    }

    /** Highest absolute sample, 0 to 1. */
    static double peak(byte[] pcm) {
        int peak = 0;
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            int sample = (short) ((pcm[i] & 0xff) | (pcm[i + 1] << 8));
            peak = Math.max(peak, Math.abs(sample));
        }
        return peak / 32768.0;
    }

    /**
     * @param microphone false if no microphone could be opened
     * @param level      peak level 0 to 1
     * @param text       recognised text, empty if nothing was understood or no model is installed
     */
    public record Result(boolean microphone, double level, String text) {
        public boolean silent() {
            return level < SILENCE;
        }
    }
}
