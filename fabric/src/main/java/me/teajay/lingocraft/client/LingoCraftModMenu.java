package me.teajay.lingocraft.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.teajay.lingocraft.client.gui.LanguageSetupScreen;

/**
 * Opens the language setup from Mod Menu's config button.
 */
public class LingoCraftModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return LanguageSetupScreen::new;
    }
}
