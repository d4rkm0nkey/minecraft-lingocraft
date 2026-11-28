package me.teajay.lingocraft.client.gui.book;

import com.mojang.blaze3d.platform.InputConstants;
import me.teajay.lingocraft.voice.VoiceCommands;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/**
 * Key B: opens the inventory with the command book; in creative, where the inventory has no room for it, the book on
 * its own.
 */
public final class CommandBookKey {
    public static final KeyMapping KEY = new KeyMapping("key.lingocraft.command_book", InputConstants.KEY_B, VoiceCommands.CATEGORY);

    private CommandBookKey() {
    }

    public static void tick(Minecraft client) {
        while (KEY.consumeClick()) {
            if (client.player == null || client.gui.screen() != null) {
                continue;
            }
            if (client.player.hasInfiniteMaterials()) {
                client.gui.setScreen(new CommandBookScreen(null));
            } else {
                InventoryBook.setOpen(true);
                client.gui.setScreen(new InventoryScreen(client.player));
            }
        }
    }
}
