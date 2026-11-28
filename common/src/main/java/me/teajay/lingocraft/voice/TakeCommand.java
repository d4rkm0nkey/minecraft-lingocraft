package me.teajay.lingocraft.voice;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.OptionalInt;

/**
 * "take <item>": puts the item into the selected hotbar slot, like the middle mouse button.
 * Uses the same packets as a player clicking in the inventory, so it works on servers without the mod.
 */
final class TakeCommand {
    /** Slots of the player inventory: 0-8 hotbar, 9-35 main inventory. In the inventory menu the main slots have the same numbers. */
    private static final int MAIN_INVENTORY_END = Inventory.INVENTORY_SIZE;
    /** In the inventory menu the hotbar starts at slot 36. */
    private static final int HOTBAR_MENU_START = 36;

    private TakeCommand() {
    }

    /**
     * @param slot     inventory slot of the item, or -1 if the player does not have it
     * @param quantity how many to take, empty for the whole stack
     */
    static boolean execute(Minecraft client, int slot, Item item, OptionalInt quantity) {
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
            int available = inventory.getItem(slot).getCount();
            int target = freeHotbarSlot(inventory);
            if (quantity.isPresent() && quantity.getAsInt() < available && inventory.getItem(target).isEmpty()) {
                takeSome(client, player, slot, target, quantity.getAsInt());
            } else {
                client.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, inventory.getSelectedSlot(), ContainerInput.SWAP, player);
            }
            return true;
        }
        if (player.hasInfiniteMaterials()) {
            // like the middle mouse button: keep the held item if there is a free hotbar slot
            int target = freeHotbarSlot(inventory);
            ItemStack stack = new ItemStack(item);
            stack.setCount(Math.min(quantity.orElse(stack.getMaxStackSize()), stack.getMaxStackSize()));
            inventory.setSelectedSlot(target);
            // the hotbar starts at slot 36 of the inventory menu
            client.gameMode.handleCreativeModeItemAdd(stack, HOTBAR_MENU_START + target);
            inventory.setItem(target, stack);
            return true;
        }
        return false;
    }

    /**
     * Moves part of a stack into an empty hotbar slot with the clicks a player would make: pick up the stack, place one
     * item per right click, put the rest back.
     */
    private static void takeSome(Minecraft client, LocalPlayer player, int from, int hotbarSlot, int amount) {
        int container = player.inventoryMenu.containerId;
        int to = HOTBAR_MENU_START + hotbarSlot;
        client.gameMode.handleContainerInput(container, from, 0, ContainerInput.PICKUP, player);
        for (int i = 0; i < amount; i++) {
            client.gameMode.handleContainerInput(container, to, 1, ContainerInput.PICKUP, player);
        }
        client.gameMode.handleContainerInput(container, from, 0, ContainerInput.PICKUP, player);
        player.getInventory().setSelectedSlot(hotbarSlot);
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
