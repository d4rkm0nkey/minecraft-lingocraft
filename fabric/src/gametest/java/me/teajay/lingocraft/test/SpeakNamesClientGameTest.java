package me.teajay.lingocraft.test;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.audio.ItemNameSpeaker;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.data.LanguageDownloads;
import me.teajay.lingocraft.lang.LingoLanguages;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Selects items in the hotbar and checks that their names are spoken with the Italian voice, with article.
 * Needs {@code LINGOCRAFT_SPIKE_DIR} with {@code voices-work/lingocraft-voice-it_it-1} (from tools/voices/build.sh);
 * skipped otherwise.
 */
public class SpeakNamesClientGameTest implements FabricClientGameTest {
    /** The voice loads once (about half a second) before the first name. */
    private static final int SPEAK_TICKS = 100;

    @Override
    public void runTest(ClientGameTestContext context) {
        String spikeDir = System.getenv("LINGOCRAFT_SPIKE_DIR");
        LanguageData voice = LanguageData.find("it_it", LanguageData.Kind.VOICE).orElseThrow();
        Path source = spikeDir == null ? null : Path.of(spikeDir, "voices-work", voice.id());
        if (source == null || !Files.isDirectory(source)) {
            LingoCraft.LOG.warn("SpeakNamesClientGameTest skipped, no voice in LINGOCRAFT_SPIKE_DIR");
            return;
        }
        Path installed = LanguageDownloads.store().directory(voice);
        try {
            if (!Files.exists(installed)) {
                Files.createDirectories(installed.getParent());
                Files.createSymbolicLink(installed, source.toAbsolutePath());
            }
            context.runOnClient(client -> {
                LingoCraft.setConfig(new LingoConfig("de_de", "it_it"));
                LingoLanguages.onLanguageReload(client.getResourceManager());
                ItemNameSpeaker.refresh();
            });

            try (TestSingleplayerContext world = context.worldBuilder().create()) {
                world.getServer().runCommand("item replace entity @a hotbar.1 with minecraft:oak_log");
                world.getServer().runCommand("item replace entity @a hotbar.2 with minecraft:shield");
                context.waitTicks(10);

                context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
                assertSpeaks(context, "il tronco di quercia");

                context.waitTicks(30);
                context.getInput().pressKey(options -> options.keyHotbarSlots[2]);
                assertSpeaks(context, "lo scudo");
            }
        } catch (IOException e) {
            throw new AssertionError("Could not install the test voice", e);
        } finally {
            try {
                if (Files.isSymbolicLink(installed)) {
                    Files.delete(installed);
                }
            } catch (IOException ignored) {
            }
        }
    }

    private static void assertSpeaks(ClientGameTestContext context, String text) {
        context.waitFor(client -> text.equals(ItemNameSpeaker.lastText()) && ItemNameSpeaker.isSpeaking(), SPEAK_TICKS);
        // the name lasts about a second; if the generated buffer was not accepted the engine stops it right away
        context.waitTicks(5);
        if (!context.computeOnClient(client -> ItemNameSpeaker.isSpeaking())) {
            throw new AssertionError("'" + text + "' stopped early, the generated audio was probably not played");
        }
    }
}
