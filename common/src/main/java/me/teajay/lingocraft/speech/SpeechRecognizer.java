package me.teajay.lingocraft.speech;

import com.google.gson.JsonParser;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Offline speech recognition with a Vosk model for one language.
 * <p>
 * Recognition is free (no grammar): the small models do not know most item names, so restricting them to a grammar
 * of item names maps compounds to wrong words. {@code CommandMatcher} finds the item in the free text instead.
 */
public final class SpeechRecognizer implements AutoCloseable {
    /** Vosk models expect 16 kHz, 16 bit, mono, little endian PCM. */
    public static final float SAMPLE_RATE = 16000f;

    private final Model model;

    /**
     * @param modelDir an unpacked Vosk model, e.g. {@code vosk-model-small-de-0.15}
     */
    public SpeechRecognizer(Path modelDir) throws IOException {
        LibVosk.setLogLevel(LogLevel.WARNINGS);
        this.model = new Model(modelDir.toAbsolutePath().toString());
    }

    /** Recognises one utterance and returns the text in lower case, empty if nothing was understood. */
    public String recognize(byte[] pcm) throws IOException {
        try (Recognizer recognizer = new Recognizer(model, SAMPLE_RATE)) {
            recognizer.acceptWaveForm(pcm, pcm.length);
            return JsonParser.parseString(recognizer.getFinalResult()).getAsJsonObject().get("text").getAsString();
        }
    }

    @Override
    public void close() {
        model.close();
    }
}
