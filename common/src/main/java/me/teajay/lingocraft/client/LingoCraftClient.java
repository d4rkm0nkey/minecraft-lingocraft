package me.teajay.lingocraft.client;

import me.teajay.lingocraft.audio.ItemNameSpeaker;
import me.teajay.lingocraft.data.DataUpdates;
import me.teajay.lingocraft.client.gui.book.CommandBookKey;
import me.teajay.lingocraft.voice.VoiceCommands;
import net.minecraft.client.Minecraft;

/**
 * Client tick work, called by the loaders at the end of every client tick.
 */
public final class LingoCraftClient {
    private LingoCraftClient() {
    }

    public static void tick(Minecraft client) {
        Onboarding.tick(client);
        DataUpdates.tick(client);
        ItemNameSpeaker.tick(client);
        VoiceCommands.tick(client);
        CommandBookKey.tick(client);
    }
}
