package me.teajay.lingocraft.client.gui.book;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import org.jspecify.annotations.Nullable;

/**
 * The command book on its own, for the creative inventory (no recipe book there) and windows too narrow for the
 * book next to the inventory.
 */
public class CommandBookScreen extends Screen {
    private final @Nullable Screen parent;
    private @Nullable CommandBookPanel panel;
    /** Widgets must not change while a click is handled, so a new template is built on the next tick. */
    private boolean rebuildRequested;

    public CommandBookScreen(@Nullable Screen parent) {
        super(Component.translatable("lingocraft.book.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (panel != null) {
            panel.close();
        }
        panel = new CommandBookPanel(minecraft);
        int x = (width - CommandBookPanel.WIDTH) / 2;
        int y = Math.max(4, (height - CommandBookPanel.HEIGHT - 26) / 2);
        panel.build(x, y, this::addRenderableWidget, () -> rebuildRequested = true);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(x, y + CommandBookPanel.HEIGHT + 4, CommandBookPanel.WIDTH, 20).build());
    }

    @Override
    public void tick() {
        if (rebuildRequested) {
            rebuildRequested = false;
            rebuildWidgets();
        }
        if (panel != null) {
            panel.tick();
        }
    }

    @Override
    public void removed() {
        if (panel != null) {
            panel.close();
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    public @Nullable CommandBookPanel panel() {
        return panel;
    }
}
