package me.teajay.lingocraft.test;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.data.LanguageDownloads;
import me.teajay.lingocraft.lang.LingoLanguages;
import me.teajay.lingocraft.voice.VoiceCommands;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Voice commands with recorded Spanish sentences instead of a microphone: native language German, learning Spanish.
 * <p>
 * Needs {@code LINGOCRAFT_SPIKE_DIR} like {@link SpeechClientGameTest} ({@code models/vosk-model-small-es-0.42} and
 * {@code tts2/es-18.wav} to {@code es-20.wav}, {@code es-24.wav} and {@code es-25.wav} from {@code tools/spike/phrases.tsv}); skipped without it.
 */
public class VoiceCommandClientGameTest implements FabricClientGameTest {
    /** Loading the speech model takes a while on a busy machine. */
    private static final int RECOGNITION_TICKS = 400;

    @Override
    public void runTest(ClientGameTestContext context) {
        String spikeDir = System.getenv("LINGOCRAFT_SPIKE_DIR");
        if (spikeDir == null) {
            LingoCraft.LOG.warn("VoiceCommandClientGameTest skipped, LINGOCRAFT_SPIKE_DIR is not set");
            return;
        }
        Path dir = Path.of(spikeDir);
        LanguageData model = LanguageData.find("es_es", LanguageData.Kind.SPEECH_MODEL).orElseThrow();
        Path installed = LanguageDownloads.store().directory(model);
        try {
            if (!Files.exists(installed)) {
                Files.createDirectories(installed.getParent());
                Files.createSymbolicLink(installed, dir.resolve("models").resolve(model.id()).toAbsolutePath());
            }
            context.runOnClient(client -> {
                LingoCraft.setConfig(new LingoConfig("de_de", "es_es"));
                LingoLanguages.onLanguageReload(client.getResourceManager());
            });

            try (TestSingleplayerContext world = context.worldBuilder().create()) {
                world.getServer().runCommand("gamemode survival @a");
                // inventory.11 is slot 20, in the main inventory and not in the hotbar
                world.getServer().runCommand("item replace entity @a inventory.11 with minecraft:oak_log 32");
                world.getServer().runCommand("item replace entity @a inventory.12 with minecraft:torch 64");
                context.waitTicks(10);

                say(context, dir.resolve("tts2/es-18.wav"));
                context.waitFor(client -> selected(client) == Items.OAK_LOG, RECOGNITION_TICKS);
                assertFeedback(context, "\"toma el tronco de roble\" ✔");

                say(context, dir.resolve("tts2/es-20.wav"));
                context.waitFor(client -> feedback().contains("Ahumador"), RECOGNITION_TICKS);
                // messages are in the game language, English in the test client
                assertFeedbackContains(context, "you have no");

                // "toma dos antorchas": two torches into a free hotbar slot, 62 stay in the inventory
                say(context, dir.resolve("tts2/es-24.wav"));
                context.waitFor(client -> selected(client) == Items.TORCH, RECOGNITION_TICKS);
                context.waitTicks(10);
                int inHand = context.computeOnClient(client -> client.player.getInventory().getSelectedItem().getCount());
                int left = context.computeOnClient(client -> client.player.getInventory().getItem(21).getCount());
                if (inHand != 2 || left != 62) {
                    throw new AssertionError("Expected 2 torches in hand and 62 left, got " + inHand + " and " + left);
                }

                world.getServer().runCommand("gamemode creative @a");
                context.waitTicks(10);
                say(context, dir.resolve("tts2/es-19.wav"));
                context.waitFor(client -> selected(client) == Items.DIAMOND_PICKAXE, RECOGNITION_TICKS);
                boolean logKept = context.computeOnClient(client -> client.player.getInventory().contains(new net.minecraft.world.item.ItemStack(Items.OAK_LOG)));
                if (!logKept) {
                    throw new AssertionError("The oak log was replaced; creative take must use a free hotbar slot");
                }
                context.takeScreenshot("lingocraft-voice-command");

                // "toma una piedra": one stone in creative, not a stack
                say(context, dir.resolve("tts2/es-25.wav"));
                context.waitFor(client -> selected(client) == Items.STONE, RECOGNITION_TICKS);
                int stones = context.computeOnClient(client -> client.player.getInventory().getSelectedItem().getCount());
                if (stones != 1) {
                    throw new AssertionError("Expected one stone, got " + stones);
                }
            }
        } catch (Exception e) {
            throw new AssertionError("Voice command test failed", e);
        } finally {
            try {
                if (Files.isSymbolicLink(installed)) {
                    Files.delete(installed);
                }
            } catch (java.io.IOException ignored) {
            }
        }
    }

    private static void say(ClientGameTestContext context, Path wav) throws Exception {
        byte[] pcm;
        try (AudioInputStream in = AudioSystem.getAudioInputStream(wav.toFile())) {
            pcm = in.readAllBytes();
        }
        context.runOnClient(client -> VoiceCommands.process(client, pcm));
        context.waitTicks(2);
    }

    private static Item selected(net.minecraft.client.Minecraft client) {
        return client.player == null ? Items.AIR : client.player.getInventory().getSelectedItem().getItem();
    }

    private static String feedback() {
        Component message = VoiceCommands.lastFeedback();
        return message == null ? "" : message.getString();
    }

    private static void assertFeedback(ClientGameTestContext context, String expected) {
        String actual = context.computeOnClient(client -> feedback());
        if (!actual.equals(expected)) {
            throw new AssertionError("Feedback: expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertFeedbackContains(ClientGameTestContext context, String expected) {
        String actual = context.computeOnClient(client -> feedback());
        if (!actual.contains(expected)) {
            throw new AssertionError("Feedback <" + actual + "> does not contain <" + expected + ">");
        }
    }
}
