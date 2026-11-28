package me.teajay.lingocraft.voice;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * "take <item>": puts the item into the selected hotbar slot, like the middle mouse button.
 * Uses the same packets as a player clicking in the inventory, so it works on servers without the mod.
 */
final class TakeCommand {
    /** Slots of the player inventory: 0-8 hotbar, 9-35 main inventory. In the inventory menu the main slots have the same numbers. */
    private static final int MAIN_INVENTORY_END = Inventory.INVENTORY_SIZE;

    private TakeCommand() {
    }

    /** @param slot inventory slot of the item, or -1 if the player does not have it */
    static boolean execute(Minecraft client, int slot, Item item) {
        LocalPlayer player = client.player;
        if (player == null || client.gameMode == null) {
            return false;
        }
        Inventory inventory = player.getInventory();
        if (Inventory.isHotbarSlot(slot)) {
            inventory.setSelectedSlot(slot);
            return true;
        }
        if (slot >= Inventory.SELECTION_SIZE && slot < MAIN_INVENTORY_END) {
            client.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, inventory.getSelectedSlot(), ContainerInput.SWAP, player);
            return true;
        }
        if (player.hasInfiniteMaterials()) {
            // like the middle mouse button: keep the held item if there is a free hotbar slot
            int target = freeHotbarSlot(inventory);
            ItemStack stack = new ItemStack(item);
            stack.setCount(stack.getMaxStackSize());
            inventory.setSelectedSlot(target);
            // the hotbar starts at slot 36 of the inventory menu
            client.gameMode.handleCreativeModeItemAdd(stack, 36 + target);
            inventory.setItem(target, stack);
            return true;
        }
        return false;
    }

    /** The selected slot if it is empty, else the first empty hotbar slot, else the selected slot. */
    private static int freeHotbarSlot(Inventory inventory) {
        int selected = inventory.getSelectedSlot();
        if (inventory.getItem(selected).isEmpty()) {
            return selected;
        }
        for (int slot = 0; slot < Inventory.SELECTION_SIZE; slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                return slot;
            }
        }
        return selected;
    }
}
