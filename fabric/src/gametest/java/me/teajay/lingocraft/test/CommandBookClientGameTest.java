package me.teajay.lingocraft.test;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.client.gui.book.CommandBookPanel;
import me.teajay.lingocraft.client.gui.book.CommandBookScreen;
import me.teajay.lingocraft.client.gui.book.InventoryBook;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.data.LanguageDownloads;
import me.teajay.lingocraft.lang.LingoLanguages;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Opens the command book in the survival inventory, practises the example sentence with a recording, closes the book
 * and opens it on its own in creative with key B. Practising needs {@code LINGOCRAFT_SPIKE_DIR}, see
 * {@link VoiceCommandClientGameTest}; without it that part is skipped.
 */
public class CommandBookClientGameTest implements FabricClientGameTest {
    /** Loading the speech model takes a while on a busy machine. */
    private static final int RECOGNITION_TICKS = 400;

    @Override
    public void runTest(ClientGameTestContext context) {
        String spikeDir = System.getenv("LINGOCRAFT_SPIKE_DIR");
        LanguageData model = LanguageData.find("es_es", LanguageData.Kind.SPEECH_MODEL).orElseThrow();
        Path installed = LanguageDownloads.store().directory(model);
        LanguageData voice = LanguageData.find("es_es", LanguageData.Kind.VOICE).orElseThrow();
        Path voiceInstalled = LanguageDownloads.store().directory(voice);
        Path voiceSource = spikeDir == null ? null : Path.of(spikeDir, "voices-work", voice.id());
        try {
            if (spikeDir != null && !Files.exists(installed)) {
                Files.createDirectories(installed.getParent());
                Files.createSymbolicLink(installed, Path.of(spikeDir, "models", model.id()).toAbsolutePath());
            }
            if (voiceSource != null && Files.isDirectory(voiceSource) && !Files.exists(voiceInstalled)) {
                Files.createSymbolicLink(voiceInstalled, voiceSource.toAbsolutePath());
            }
            context.runOnClient(client -> {
                LingoConfig config = new LingoConfig("de_de", "es_es");
                config.commandBookOpen = false;
                LingoCraft.setConfig(config);
                LingoLanguages.onLanguageReload(client.getResourceManager());
            });

            try (TestSingleplayerContext world = context.worldBuilder().create()) {
                world.getServer().runCommand("gamemode survival @a");
                world.getServer().runCommand("give @a minecraft:oak_log 8");
                world.getServer().runCommand("give @a minecraft:torch 16");
                context.waitTicks(10);
                context.getInput().pressKey(options -> options.keyInventory);
                context.waitForScreen(InventoryScreen.class);

                context.clickScreenButton("lingocraft.book.button");
                context.waitFor(client -> InventoryBook.panel() != null, 20);
                context.waitTicks(5);
                context.takeScreenshot("lingocraft-command-book");

                // the templates: take, look, see, give; the sentence follows the template
                for (String expected : new String[]{"Mira, hay ", "Veo ", "Dame ", "toma "}) {
                    context.runOnClient(client -> InventoryBook.panel().switchTemplate(1));
                    context.waitTicks(2);
                    String sentence = context.computeOnClient(client -> InventoryBook.panel().exampleSentence());
                    if (!sentence.startsWith(expected)) {
                        throw new AssertionError("Expected a sentence starting with '" + expected + "', got '" + sentence + "'");
                    }
                    if (expected.equals("Veo ")) {
                        context.takeScreenshot("lingocraft-command-book-see");
                    }
                }

                // "Listen" speaks the example with the Spanish voice
                if (Files.exists(voiceInstalled)) {
                    context.clickScreenButton("lingocraft.book.listen");
                    context.waitFor(client -> me.teajay.lingocraft.audio.ItemNameSpeaker.isSpeaking(), RECOGNITION_TICKS);
                }

                // ▶ switches the example to the next item of the inventory
                String before = context.computeOnClient(client -> InventoryBook.panel().exampleKey());
                context.clickScreenButton("lingocraft.book.next");
                context.waitTicks(2);
                String after = context.computeOnClient(client -> InventoryBook.panel().exampleKey());
                if (after.equals(before) || !(after.equals("block.minecraft.oak_log") || after.equals("block.minecraft.torch"))) {
                    throw new AssertionError("▶ should switch between the inventory items, was " + before + " and is " + after);
                }

                // a left click on the oak log in the first hotbar slot makes it the example and does not pick it up
                double[] slot = context.computeOnClient(client -> {
                    var screen = client.gui.screen();
                    int left = InventoryBook.shiftedLeftPos(screen.width, 176);
                    int top = (screen.height - 166) / 2;
                    var window = client.getWindow();
                    return new double[]{(left + 16) * (double) window.getScreenWidth() / window.getGuiScaledWidth(),
                            (top + 150) * (double) window.getScreenHeight() / window.getGuiScaledHeight()};
                });
                context.getInput().setCursorPos(slot[0], slot[1]);
                context.waitTick();
                // in 26.3 the left mouse button is 1
                context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
                context.waitTicks(2);
                String clicked = context.computeOnClient(client -> InventoryBook.panel().exampleKey());
                boolean carried = context.computeOnClient(client -> !client.player.containerMenu.getCarried().isEmpty());
                if (!clicked.equals("block.minecraft.oak_log") || carried) {
                    throw new AssertionError("Click should set the oak log as example without picking it up: " + clicked + ", carried " + carried);
                }

                if (spikeDir != null) {
                    byte[] pcm;
                    try (AudioInputStream in = AudioSystem.getAudioInputStream(Path.of(spikeDir, "tts2", "es-18.wav").toFile())) {
                        pcm = in.readAllBytes();
                    }
                    context.runOnClient(client -> InventoryBook.panel().check(pcm));
                    context.waitFor(client -> InventoryBook.panel().resultText().startsWith("✔"), RECOGNITION_TICKS);
                    context.takeScreenshot("lingocraft-command-book-practice");
                }

                context.clickScreenButton("lingocraft.book.button");
                context.waitFor(client -> InventoryBook.panel() == null, 20);
                if (context.computeOnClient(client -> LingoCraft.config().commandBookOpen)) {
                    throw new AssertionError("The book should be closed");
                }
                context.getInput().pressKey(options -> options.keyInventory);
                context.waitFor(client -> client.gui.screen() == null);

                world.getServer().runCommand("gamemode creative @a");
                context.waitTicks(10);
                context.getInput().pressKey(InputConstantsB.KEY_B);
                context.waitForScreen(CommandBookScreen.class);
                context.waitTicks(5);
                context.takeScreenshot("lingocraft-command-book-creative");
                CommandBookPanel panel = context.computeOnClient(client -> ((CommandBookScreen) client.gui.screen()).panel());
                if (panel == null) {
                    throw new AssertionError("No panel in the creative command book");
                }
                // in creative ▶ walks through all items
                String first = context.computeOnClient(client -> panel.exampleKey());
                context.clickScreenButton("lingocraft.book.next");
                context.clickScreenButton("lingocraft.book.next");
                context.waitTicks(2);
                if (context.computeOnClient(client -> panel.exampleKey()).equals(first)) {
                    throw new AssertionError("▶ should switch the example in creative");
                }
                context.takeScreenshot("lingocraft-command-book-creative-next");
            }
        } catch (Exception e) {
            throw new AssertionError("Command book test failed", e);
        } finally {
            try {
                if (Files.isSymbolicLink(voiceInstalled)) {
                    Files.delete(voiceInstalled);
                }
                if (Files.isSymbolicLink(installed)) {
                    Files.delete(installed);
                }
            } catch (java.io.IOException ignored) {
            }
        }
    }

    /** GLFW key code of B, as in {@code InputConstants}. */
    private static final class InputConstantsB {
        static final int KEY_B = com.mojang.blaze3d.platform.InputConstants.KEY_B;
    }
}
