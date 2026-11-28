package me.teajay.lingocraft.client.gui.book;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The button next to the recipe book button: a book and quill on a button. */
public final class BookButton extends Button {
    public static final int WIDTH = 20;
    public static final int HEIGHT = 18;
    private static final ItemStack ICON = new ItemStack(Items.WRITABLE_BOOK);

    public BookButton(int x, int y, Runnable onPress) {
        super(x, y, WIDTH, HEIGHT, Component.translatable("lingocraft.book.button"), button -> onPress.run(), DEFAULT_NARRATION);
        setTooltip(Tooltip.create(Component.translatable("lingocraft.book.button")));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        extractDefaultSprite(graphics);
        graphics.item(ICON, getX() + 2, getY() + 1);
    }
}
