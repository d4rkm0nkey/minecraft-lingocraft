package me.teajay.lingocraft.mixin.client;

import me.teajay.lingocraft.client.gui.book.CommandBookPanel;
import me.teajay.lingocraft.client.gui.book.InventoryBook;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks of the survival inventory the command book needs; the methods live in {@link AbstractRecipeBookScreen}.
 */
@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin<T extends RecipeBookMenu> extends AbstractContainerScreen<T> {
    private AbstractRecipeBookScreenMixin(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "containerTick", at = @At("TAIL"))
    private void lingocraft$tickCommandBook(CallbackInfo ci) {
        if (!((Object) this instanceof InventoryScreen)) {
            return;
        }
        if (InventoryBook.takeRebuildRequest()) {
            rebuildWidgets();
        }
        CommandBookPanel panel = InventoryBook.panel();
        if (panel != null) {
            panel.tick();
        }
    }

    /**
     * While the command book is open, a plain left click on an item makes it the example instead of picking it up.
     * Shift clicks, right clicks and clicks with an item on the cursor work as usual.
     */
    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void lingocraft$useAsExample(@Nullable Slot slot, int slotId, int buttonNum, ContainerInput input, CallbackInfo ci) {
        CommandBookPanel panel = InventoryBook.panel();
        if (panel != null && (Object) this instanceof InventoryScreen && slot != null && slot.hasItem()
                && input == ContainerInput.PICKUP && buttonNum == 0 && menu.getCarried().isEmpty()) {
            panel.setExample(slot.getItem());
            ci.cancel();
        }
    }

    @Inject(method = "hasClickedOutside", at = @At("RETURN"), cancellable = true)
    private void lingocraft$clickOnBookIsInside(double mx, double my, int xo, int yo, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && (Object) this instanceof InventoryScreen && InventoryBook.contains(mx, my)) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public void removed() {
        super.removed();
        if ((Object) this instanceof InventoryScreen) {
            InventoryBook.setPanel(null, 0, 0);
        }
    }
}
