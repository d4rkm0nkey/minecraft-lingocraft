import com.google.gson.JsonParser;
import com.k2fsa.sherpa.onnx.GeneratedAudio;
import com.k2fsa.sherpa.onnx.OfflineTts;
import com.k2fsa.sherpa.onnx.OfflineTtsConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Feasibility of speaking any text at runtime: Piper voices through sherpa-onnx. Measures load time and time per
 * sentence, saves the sentences as WAV and lets Vosk recognise them as a check of intelligibility.
 * Usage: java -cp <sherpa jvm + native jar, vosk, jna, gson> TtsSpike.java <spike dir> <voice dir name> <vosk model> <threads> <sentence>...
 */
public class TtsSpike {
    public static void main(String[] args) throws Exception {
        Path spike = Path.of(args[0]);
        Path voice = spike.resolve("tts").resolve(args[1]);
        String name = args[1];
        Path onnx;
        try (var files = java.nio.file.Files.list(voice)) {
            onnx = files.filter(f -> f.toString().endsWith(".onnx")).findFirst().orElseThrow();
        }
        int threads = Integer.parseInt(args[3]);
        List<String> sentences = List.of(args).subList(4, args.length);

        long t0 = System.nanoTime();
        OfflineTtsConfig config = OfflineTtsConfig.builder()
                .setModel(OfflineTtsModelConfig.builder()
                        .setVits(OfflineTtsVitsModelConfig.builder()
                                .setModel(onnx.toString())
                                .setTokens(voice.resolve("tokens.txt").toString())
                                .setDataDir(voice.resolve("espeak-ng-data").toString())
                                .setLengthScale(1.3f)
                                .build())
                        .setNumThreads(threads)
                        .setDebug(false)
                        .build())
                .build();
        OfflineTts tts = new OfflineTts(config);
        System.out.printf(Locale.ROOT, "%s: load %d ms, %d Hz%n", name, (System.nanoTime() - t0) / 1_000_000, tts.getSampleRate());

        LibVosk.setLogLevel(LogLevel.WARNINGS);
        Model vosk = new Model(spike.resolve("models").resolve(args[2]).toString());
        int i = 0;
        for (String sentence : sentences) {
            long t = System.nanoTime();
            GeneratedAudio audio = tts.generate(sentence, 0, 1.0f);
            long ms = (System.nanoTime() - t) / 1_000_000;
            float[] samples = audio.getSamples();
            double seconds = (double) samples.length / audio.getSampleRate();
            audio.save(spike.resolve("tts/out-" + name + "-" + (i++) + ".wav").toString());
            byte[] pcm = to16k(samples, audio.getSampleRate());
            String heard;
            try (Recognizer recognizer = new Recognizer(vosk, 16000)) {
                recognizer.acceptWaveForm(pcm, pcm.length);
                heard = JsonParser.parseString(recognizer.getFinalResult()).getAsJsonObject().get("text").getAsString();
            }
            System.out.printf(Locale.ROOT, "%5d ms for %.1f s audio | %-40s | heard: %s%n", ms, seconds, sentence, heard);
        }
        tts.release();
    }

    /** Linear resampling to 16 kHz 16 bit for Vosk. */
    static byte[] to16k(float[] samples, int rate) {
        int n = (int) ((long) samples.length * 16000 / rate);
        byte[] out = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            double pos = (double) i * rate / 16000;
            int a = (int) pos;
            double f = pos - a;
            double v = samples[Math.min(a, samples.length - 1)] * (1 - f) + samples[Math.min(a + 1, samples.length - 1)] * f;
            short s = (short) Math.max(-32768, Math.min(32767, Math.round(v * 32767)));
            out[2 * i] = (byte) s;
            out[2 * i + 1] = (byte) (s >> 8);
        }
        return out;
    }
}
