package me.teajay.lingocraft.mixin.client;

import me.teajay.lingocraft.client.gui.book.BookButton;
import me.teajay.lingocraft.client.gui.book.CommandBookPanel;
import me.teajay.lingocraft.client.gui.book.CommandBookScreen;
import me.teajay.lingocraft.client.gui.book.InventoryBook;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the command book button next to the recipe book button and, while the book is open, the book left of the
 * inventory. The recipe book and the command book close each other.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> {
    private InventoryScreenMixin(InventoryMenu menu, RecipeBookComponent<?> recipeBook, Inventory inventory, Component title) {
        super(menu, recipeBook, inventory, title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void lingocraft$addCommandBook(CallbackInfo ci) {
        if (minecraft.player == null || minecraft.player.hasInfiniteMaterials()) {
            // creative: init opened the creative inventory instead
            return;
        }
        AbstractRecipeBookScreenAccessor recipe = (AbstractRecipeBookScreenAccessor) this;
        InventoryBook.setPanel(null, 0, 0);
        if (InventoryBook.isOpen() && !recipe.lingocraft$widthTooNarrow()) {
            if (recipe.lingocraft$recipeBook().isVisible()) {
                recipe.lingocraft$recipeBook().toggleVisibility();
            }
            int shifted = InventoryBook.shiftedLeftPos(width, imageWidth);
            int dx = shifted - leftPos;
            leftPos = shifted;
            // the recipe book button was placed for the old position
            children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                    .forEach(widget -> widget.setX(widget.getX() + dx));
            CommandBookPanel panel = new CommandBookPanel(minecraft);
            int x = InventoryBook.panelX(width);
            int y = (height - CommandBookPanel.HEIGHT) / 2;
            panel.build(x, y, this::addRenderableWidget, InventoryBook::requestRebuild);
            InventoryBook.setPanel(panel, x, y);
        }
        addRenderableWidget(new BookButton(leftPos + 126, height / 2 - 22, this::lingocraft$toggleCommandBook));
    }

    private void lingocraft$toggleCommandBook() {
        if (((AbstractRecipeBookScreenAccessor) this).lingocraft$widthTooNarrow()) {
            minecraft.gui.setScreen(new CommandBookScreen(this));
            return;
        }
        InventoryBook.setOpen(!InventoryBook.isOpen());
        InventoryBook.requestRebuild();
    }

    @Inject(method = "onRecipeBookButtonClick", at = @At("TAIL"))
    private void lingocraft$closeCommandBook(CallbackInfo ci) {
        if (InventoryBook.isOpen() && ((AbstractRecipeBookScreenAccessor) this).lingocraft$recipeBook().isVisible()) {
            InventoryBook.setOpen(false);
            InventoryBook.requestRebuild();
        }
    }
}
