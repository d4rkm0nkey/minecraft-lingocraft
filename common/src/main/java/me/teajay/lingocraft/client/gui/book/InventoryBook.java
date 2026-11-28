package me.teajay.lingocraft.client.gui.book;

import me.teajay.lingocraft.LingoCraft;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.jspecify.annotations.Nullable;

/**
 * State of the command book inside the survival inventory. The inventory mixins call in here; the layout follows the
 * recipe book: the book sits left of the inventory, which moves right, and only one of both books is open.
 */
public final class InventoryBook {
    private static @Nullable CommandBookPanel panel;
    private static boolean rebuildRequested;
    private static int panelX;
    private static int panelY;

    private InventoryBook() {
    }

    public static boolean isOpen() {
        return LingoCraft.config().commandBookOpen;
    }

    public static void setOpen(boolean open) {
        LingoCraft.config().commandBookOpen = open;
        LingoCraft.saveConfig();
    }

    /** Same position as the recipe book: left of the moved inventory. */
    public static int panelX(int screenWidth) {
        return (screenWidth - RecipeBookComponent.IMAGE_WIDTH) / 2 - 86;
    }

    /** leftPos of the inventory while a book is open, like {@code RecipeBookComponent.updateScreenPosition}. */
    public static int shiftedLeftPos(int screenWidth, int imageWidth) {
        return 177 + (screenWidth - imageWidth - 200) / 2;
    }

    public static void setPanel(@Nullable CommandBookPanel newPanel, int x, int y) {
        if (panel != null && panel != newPanel) {
            panel.close();
        }
        panel = newPanel;
        panelX = x;
        panelY = y;
    }

    public static @Nullable CommandBookPanel panel() {
        return panel;
    }

    /** Whether the point lies on the open book, so a click there is no click outside the inventory. */
    public static boolean contains(double x, double y) {
        return panel != null && x >= panelX && x < panelX + CommandBookPanel.WIDTH && y >= panelY && y < panelY + CommandBookPanel.HEIGHT;
    }

    /** Rebuilds the inventory widgets on the next tick; widgets must not change while a click is handled. */
    public static void requestRebuild() {
        rebuildRequested = true;
    }

    public static boolean takeRebuildRequest() {
        boolean requested = rebuildRequested;
        rebuildRequested = false;
        return requested;
    }
}
