package me.teajay.lingocraft.client;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.client.gui.LanguageSetupScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * Opens the setup screen once per game start when the title screen shows and no languages are configured.
 */
public final class Onboarding {
    private static boolean asked;

    private Onboarding() {
    }

    /** Asks again on the next title screen; for tests. */
    public static void reset() {
        asked = false;
    }

    public static void tick(Minecraft client) {
        if (asked || LingoCraft.config().isConfigured()) {
            return;
        }
        if (client.gui.screen() instanceof TitleScreen title) {
            asked = true;
            client.gui.setScreen(new LanguageSetupScreen(title));
        }
    }
}
