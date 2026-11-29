import com.google.gson.JsonParser;
import io.github.givimad.whisperjni.WhisperContext;
import io.github.givimad.whisperjni.WhisperFullParams;
import io.github.givimad.whisperjni.WhisperJNI;
import io.github.givimad.whisperjni.WhisperSamplingStrategy;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Speech recognition engines compared on the same recordings: Vosk small, Whisper base/small, Whisper small with the
 * inventory names as prompt.
 * <p>
 * Usage: {@code java -cp <vosk, jna, whisper-jni, gson> Compare.java <engine> <language> <spike dir> <names.tsv> <out.tsv> [threads]}
 * <br>engine: vosk, whisper-base, whisper-small, whisper-small-prompt.
 * <br>Reads {@code <spike dir>/compare/<language>.list} (key, sentence, 20 inventory keys) and the 16 kHz mono
 * {@code .clean.raw}/{@code .noisy.raw} recordings next to it; writes key, variant, heard text, milliseconds, inventory.
 */
public class Compare {
    private static final Map<String, String> VOSK = Map.of("en_us", "vosk-model-small-en-us-0.15", "de_de", "vosk-model-small-de-0.15",
            "fr_fr", "vosk-model-small-fr-0.22", "es_es", "vosk-model-small-es-0.42", "it_it", "vosk-model-small-it-0.22");

    public static void main(String[] args) throws Exception {
        String engine = args[0];
        String language = args[1];
        Path spike = Path.of(args[2]);
        Path out = Path.of(args[4]);
        int threads = args.length > 5 ? Integer.parseInt(args[5]) : 4;
        Map<String, String> names = new HashMap<>();
        for (String line : Files.readAllLines(Path.of(args[3]))) {
            String[] parts = line.split("\t", 2);
            names.put(parts[0], parts[1]);
        }
        List<String[]> samples = Files.readAllLines(spike.resolve("compare/" + language + ".list")).stream().map(l -> l.split("\t")).toList();

        WhisperJNI whisper = null;
        WhisperContext context = null;
        Model vosk = null;
        if (engine.startsWith("whisper")) {
            WhisperJNI.loadLibrary();
            WhisperJNI.setLibraryLogger(null);
            whisper = new WhisperJNI();
            context = whisper.init(spike.resolve("whisper/ggml-" + (engine.contains("small") ? "small" : "base") + "-q5_1.bin"));
        } else {
            LibVosk.setLogLevel(LogLevel.WARNINGS);
            vosk = new Model(spike.resolve("models/" + VOSK.get(language)).toString());
        }

        StringBuilder result = new StringBuilder();
        for (String[] sample : samples) {
            for (String variant : List.of("clean", "noisy")) {
                byte[] pcm = padded(Files.readAllBytes(spike.resolve("compare/" + language + "." + sample[0] + "." + variant + ".raw")));
                long start = System.nanoTime();
                String heard;
                if (whisper != null) {
                    float[] audio = new float[pcm.length / 2];
                    ByteBuffer buffer = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN);
                    for (int i = 0; i < audio.length; i++) {
                        audio[i] = buffer.getShort() / 32768f;
                    }
                    WhisperFullParams params = new WhisperFullParams(WhisperSamplingStrategy.GREEDY);
                    params.language = language.substring(0, 2);
                    params.nThreads = threads;
                    params.noContext = true;
                    params.singleSegment = true;
                    params.printProgress = false;
                    params.printRealtime = false;
                    params.printTimestamps = false;
                    params.suppressBlank = true;
                    params.temperature = 0f;
                    if (engine.endsWith("prompt")) {
                        StringJoiner prompt = new StringJoiner(", ");
                        for (String key : sample[2].split(",")) {
                            prompt.add(names.get(key));
                        }
                        params.initialPrompt = prompt.toString();
                    }
                    whisper.full(context, params, audio, audio.length);
                    StringBuilder text = new StringBuilder();
                    for (int i = 0; i < whisper.fullNSegments(context); i++) {
                        text.append(whisper.fullGetSegmentText(context, i));
                    }
                    heard = text.toString().trim();
                } else {
                    try (Recognizer recognizer = new Recognizer(vosk, 16000)) {
                        recognizer.acceptWaveForm(pcm, pcm.length);
                        heard = JsonParser.parseString(recognizer.getFinalResult()).getAsJsonObject().get("text").getAsString();
                    }
                }
                long millis = (System.nanoTime() - start) / 1_000_000;
                result.append(sample[0]).append('\t').append(variant).append('\t').append(heard.replace('\t', ' '))
                        .append('\t').append(millis).append('\t').append(sample[2]).append('\n');
            }
        }
        Files.writeString(out, result);
    }

    /**
     * 0.4 s of silence before and 0.8 s after, like a push-to-talk recording. The test sentences are cut tight;
     * whisper.cpp returns nothing for input under about a second.
     */
    static byte[] padded(byte[] pcm) {
        byte[] result = new byte[pcm.length + 2 * 16000 * 12 / 10];
        System.arraycopy(pcm, 0, result, 2 * 16000 * 4 / 10, pcm.length);
        return result;
    }
}
