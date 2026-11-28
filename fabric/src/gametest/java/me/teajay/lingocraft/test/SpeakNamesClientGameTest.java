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
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Installs a tiny German audio pack (oak log and stone), selects items in the hotbar and checks that their names
 * are really played.
 */
public class SpeakNamesClientGameTest implements FabricClientGameTest {
    private static final List<String> NAMES = List.of("block.minecraft.oak_log", "block.minecraft.stone");

    @Override
    public void runTest(ClientGameTestContext context) {
        LanguageData pack = LanguageData.find("de_de", LanguageData.Kind.AUDIO_PACK).orElseThrow();
        Path dir = LanguageDownloads.store().directory(pack);
        try {
            install(dir);
            context.runOnClient(client -> {
                LingoCraft.setConfig(new LingoConfig("en_us", "de_de"));
                LingoLanguages.onLanguageReload(client.getResourceManager());
                ItemNameSpeaker.refresh();
            });

            try (TestSingleplayerContext world = context.worldBuilder().create()) {
                world.getServer().runCommand("item replace entity @a hotbar.1 with minecraft:oak_log");
                world.getServer().runCommand("item replace entity @a hotbar.2 with minecraft:stone");
                context.waitTicks(10);

                context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
                assertSpeaks(context, "block.minecraft.oak_log");

                context.waitTicks(30);
                context.getInput().pressKey(options -> options.keyHotbarSlots[2]);
                assertSpeaks(context, "block.minecraft.stone");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            delete(dir);
        }
    }

    private static void assertSpeaks(ClientGameTestContext context, String key) {
        context.waitFor(client -> {
            Identifier played = ItemNameSpeaker.lastPlayed();
            return played != null && played.getPath().endsWith("/" + key) && ItemNameSpeaker.isSpeaking();
        }, 40);
        // the name is about a second long; if its buffer failed to load the engine drops it right away
        context.waitTicks(5);
        if (!context.computeOnClient(client -> ItemNameSpeaker.isSpeaking())) {
            throw new AssertionError("The name " + key + " stopped early, the audio was probably not loaded");
        }
    }

    private static void install(Path dir) throws IOException {
        Files.createDirectories(dir);
        for (String name : NAMES) {
            try (InputStream in = SpeakNamesClientGameTest.class.getResourceAsStream("/audio/" + name + ".ogg")) {
                if (in == null) {
                    throw new IOException("Missing test audio " + name);
                }
                Files.copy(in, dir.resolve(name + ".ogg"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static void delete(Path dir) {
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(file);
            }
        } catch (IOException ignored) {
        }
    }
}
