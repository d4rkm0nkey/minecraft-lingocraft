package me.teajay.lingocraft.test;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.audio.GeneratedSounds;
import me.teajay.lingocraft.audio.ItemNameSpeaker;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Feasibility test: speech synthesis with sherpa-onnx 1.13 (Piper voice with eSpeak) inside the running game, played
 * through the sound engine. Needs {@code LINGOCRAFT_SPIKE_DIR} with {@code tts/vits-piper-it_IT-paola-medium} and the
 * sherpa jars in {@code .spike/sherpa}; skipped otherwise. Uses reflection, so the mod does not depend on sherpa.
 */
public class TtsClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        String spikeDir = System.getenv("LINGOCRAFT_SPIKE_DIR");
        Path voice = spikeDir == null ? null : Path.of(spikeDir, "tts", "vits-piper-it_IT-paola-medium");
        if (voice == null || !Files.isDirectory(voice) || !available()) {
            LingoCraft.LOG.warn("TtsClientGameTest skipped, no sherpa-onnx or voice");
            return;
        }
        try {
            long start = System.nanoTime();
            Object tts = createTts(voice);
            long load = (System.nanoTime() - start) / 1_000_000;
            start = System.nanoTime();
            Object audio = tts.getClass().getMethod("generate", String.class, int.class, float.class).invoke(tts, "Guarda, c'è una porta di quercia.", 0, 1.0f);
            long generate = (System.nanoTime() - start) / 1_000_000;
            float[] samples = (float[]) audio.getClass().getMethod("getSamples").invoke(audio);
            int rate = (int) audio.getClass().getMethod("getSampleRate").invoke(audio);
            LingoCraft.LOG.info("TTS in game: load {} ms, sentence {} ms, {} samples at {} Hz", load, generate, samples.length, rate);

            Identifier id = GeneratedSounds.register(samples, rate);
            context.runOnClient(client -> ItemNameSpeaker.playSound(id));
            context.waitFor(client -> ItemNameSpeaker.isSpeaking(), 40);
            // about two seconds of speech; if the buffer was not accepted the engine stops it right away
            context.waitTicks(20);
            if (!context.computeOnClient(client -> ItemNameSpeaker.isSpeaking())) {
                throw new AssertionError("The generated sentence stopped early");
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Speech synthesis failed", e);
        }
    }

    private static boolean available() {
        try {
            Class.forName("com.k2fsa.sherpa.onnx.OfflineTts");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static Object createTts(Path voice) throws ReflectiveOperationException {
        String name = voice.getFileName().toString().replace("vits-piper-", "");
        Class<?> vitsClass = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig");
        Object vitsBuilder = vitsClass.getMethod("builder").invoke(null);
        call(vitsBuilder, "setModel", voice.resolve(name + ".onnx").toString());
        call(vitsBuilder, "setTokens", voice.resolve("tokens.txt").toString());
        call(vitsBuilder, "setDataDir", voice.resolve("espeak-ng-data").toString());
        vitsBuilder.getClass().getMethod("setLengthScale", float.class).invoke(vitsBuilder, 1.3f);
        Object vits = vitsBuilder.getClass().getMethod("build").invoke(vitsBuilder);
        Class<?> modelClass = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsModelConfig");
        Object modelBuilder = modelClass.getMethod("builder").invoke(null);
        modelBuilder.getClass().getMethod("setVits", vitsClass).invoke(modelBuilder, vits);
        modelBuilder.getClass().getMethod("setNumThreads", int.class).invoke(modelBuilder, 2);
        Object model = modelBuilder.getClass().getMethod("build").invoke(modelBuilder);
        Class<?> configClass = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsConfig");
        Object configBuilder = configClass.getMethod("builder").invoke(null);
        configBuilder.getClass().getMethod("setModel", modelClass).invoke(configBuilder, model);
        Object config = configBuilder.getClass().getMethod("build").invoke(configBuilder);
        return Class.forName("com.k2fsa.sherpa.onnx.OfflineTts").getConstructor(configClass).newInstance(config);
    }

    private static void call(Object builder, String method, String value) throws ReflectiveOperationException {
        Method m = builder.getClass().getMethod(method, String.class);
        m.invoke(builder, value);
    }
}
