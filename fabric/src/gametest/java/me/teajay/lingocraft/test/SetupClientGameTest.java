package me.teajay.lingocraft.test;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.client.Onboarding;
import me.teajay.lingocraft.client.gui.LanguageSetupScreen;
import me.teajay.lingocraft.core.config.LingoConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/**
 * Without config the setup screen opens on the title screen; "Done" stores the default choice.
 * The test client runs in English, which is supported, so the default is English to German.
 */
public class SetupClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            LingoCraft.setConfig(new LingoConfig());
            Onboarding.reset();
            client.gui.setScreen(new TitleScreen());
        });
        context.waitForScreen(LanguageSetupScreen.class);
        context.waitTicks(5);
        context.takeScreenshot("lingocraft-setup");

        context.clickScreenButton("lingocraft.setup.done");
        context.waitForScreen(TitleScreen.class);

        LingoConfig config = LingoCraft.config();
        if (!"en_us".equals(config.nativeLanguage) || !"de_de".equals(config.targetLanguage)) {
            throw new AssertionError("Expected en_us -> de_de, got " + config.nativeLanguage + " -> " + config.targetLanguage);
        }
        String name = context.computeOnClient(client -> Component.translatable("block.minecraft.oak_log").getString());
        if (!name.equals("Eichenstamm")) {
            throw new AssertionError("Item names not switched after setup: " + name);
        }
    }
}
