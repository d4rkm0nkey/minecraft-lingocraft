package me.teajay.lingocraft.test;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.data.DataUpdates;
import me.teajay.lingocraft.data.LanguageDownloads;
import me.teajay.lingocraft.lang.LingoLanguages;
import me.teajay.lingocraft.speech.Speech;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Updating from 0.1: languages are set, the old audio pack is on disk, the voice is missing. On the next title screen
 * the voice is downloaded from the voices release by itself and the audio pack is removed.
 */
public class UpgradeClientGameTest implements FabricClientGameTest {
    /** 59 MB from GitHub. */
    private static final int DOWNLOAD_TICKS = 20 * 120;

    @Override
    public void runTest(ClientGameTestContext context) {
        LanguageData voice = LanguageData.find("it_it", LanguageData.Kind.VOICE).orElseThrow();
        Path voiceDir = LanguageDownloads.store().directory(voice);
        Path oldPack = voiceDir.getParent().resolve("lingocraft-audio-it_it-2");
        try {
            if (Files.isSymbolicLink(voiceDir)) {
                Files.delete(voiceDir);
            }
            Files.createDirectories(oldPack);
            Files.writeString(oldPack.resolve("block.minecraft.oak_log.ogg"), "old");
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        context.runOnClient(client -> {
            LingoCraft.setConfig(new LingoConfig("de_de", "it_it"));
            LingoLanguages.onLanguageReload(client.getResourceManager());
            DataUpdates.reset();
            client.gui.setScreen(new TitleScreen());
        });
        context.waitFor(client -> !Files.exists(oldPack), 40);
        context.waitFor(client -> Speech.available("it_it"), DOWNLOAD_TICKS);
        LingoCraft.LOG.info("Upgrade test: voice installed at {}", voiceDir);
    }
}
