package me.teajay.lingocraft.voice;

import me.teajay.lingocraft.speech.SpeechRecognizer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.io.ByteArrayOutputStream;

/**
 * Records from the microphone on a background thread while push-to-talk is held.
 */
public final class Recorder {
    /** Longer recordings are cut off, a command is a few words. */
    private static final int MAX_SECONDS = 8;

    private final TargetDataLine line;
    private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
    private final Thread thread;
    private volatile boolean running = true;

    private Recorder(TargetDataLine line) {
        this.line = line;
        this.thread = new Thread(this::read, "LingoCraft Microphone");
        this.thread.setDaemon(true);
    }

    public static Recorder start() throws LineUnavailableException {
        AudioFormat format = new AudioFormat(SpeechRecognizer.SAMPLE_RATE, 16, 1, true, false);
        TargetDataLine line = AudioSystem.getTargetDataLine(format);
        line.open(format);
        line.start();
        Recorder recorder = new Recorder(line);
        recorder.thread.start();
        return recorder;
    }

    private void read() {
        byte[] buffer = new byte[3200];
        int max = (int) SpeechRecognizer.SAMPLE_RATE * 2 * MAX_SECONDS;
        while (running && pcm.size() < max) {
            int n = line.read(buffer, 0, buffer.length);
            if (n <= 0) {
                break;
            }
            synchronized (pcm) {
                pcm.write(buffer, 0, n);
            }
        }
    }

    /** Stops recording and returns what was recorded. */
    public byte[] stop() {
        running = false;
        line.stop();
        line.close();
        try {
            thread.join(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        synchronized (pcm) {
            return pcm.toByteArray();
        }
    }
}
