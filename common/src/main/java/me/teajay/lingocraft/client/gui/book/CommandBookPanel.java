package me.teajay.lingocraft.client.gui.book;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.audio.ItemNameSpeaker;
import me.teajay.lingocraft.audio.NameAudio;
import me.teajay.lingocraft.core.command.CommandLanguage;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.lang.LingoLanguages;
import me.teajay.lingocraft.voice.Recorder;
import me.teajay.lingocraft.voice.VoiceCommands;
import me.teajay.lingocraft.voice.VoiceLog;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The content of the command book: the "take" command with template, explanation and grammar in the learned and the
 * native language, an example sentence with an item, "Listen" and "Practice". Lays itself out in a rectangle and hands
 * its widgets to the screen, so the inventory and the stand-alone {@link CommandBookScreen} share it.
 */
public final class CommandBookPanel {
    public static final int WIDTH = 147;
    public static final int HEIGHT = 166;
    private static final int PADDING = 5;
    private static final int PRACTICE_TICKS = 60;
    private static final String COMMAND = "take";

    /** All items in a fixed random order, for creative and an empty inventory. */
    private static @Nullable List<Item> allItems;

    /** The example item survives reopening the inventory. */
    private static ItemStack example = new ItemStack(Items.OAK_LOG);

    private final Minecraft minecraft;
    private final Font font;
    private @Nullable MultiLineTextWidget exampleTarget;
    private @Nullable MultiLineTextWidget exampleNative;
    private @Nullable ItemIcon exampleIcon;
    /** The example lines must end above the buttons. */
    private int exampleBottom;
    private @Nullable MultiLineTextWidget result;
    private @Nullable Button practiceButton;
    private @Nullable Recorder recorder;
    private int recordingTicks;

    public CommandBookPanel(Minecraft minecraft) {
        this.minecraft = minecraft;
        this.font = minecraft.font;
        if (example.isEmpty() && minecraft.player != null) {
            example = new ItemStack(Items.OAK_LOG);
        }
    }

    /** Creates the widgets inside the rectangle; the first one is the background. */
    public void build(int x, int y, Consumer<AbstractWidget> add) {
        add.accept(new Background(x, y));
        int width = WIDTH - 2 * PADDING;
        int left = x + PADDING;
        Cursor cursor = new Cursor(y + PADDING);
        LingoConfig config = LingoCraft.config();
        Language target = LingoLanguages.targetLanguage();
        Language own = LingoLanguages.nativeLanguage();
        if (!config.isConfigured() || target == null || own == null) {
            add.accept(text(left, cursor, width, 4, Component.translatable("lingocraft.book.not_configured").withStyle(ChatFormatting.GRAY)));
            return;
        }

        add.accept(text(left, cursor, width, 1, Component.literal(target.getOrDefault(key("template"))).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        add.accept(text(left, cursor, width, 1, Component.literal(own.getOrDefault(key("template"))).withStyle(ChatFormatting.GRAY)));
        cursor.gap(3);
        add.accept(text(left, cursor, width, 2, Component.literal(target.getOrDefault(key("explanation"))).withStyle(ChatFormatting.WHITE)));
        add.accept(text(left, cursor, width, 2, Component.literal(own.getOrDefault(key("explanation"))).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
        cursor.gap(2);
        add.accept(text(left, cursor, width, 2, Component.literal(target.getOrDefault(key("grammar"))).withStyle(ChatFormatting.AQUA)));
        cursor.gap(3);

        int exampleY = cursor.y;
        exampleIcon = new ItemIcon(left, exampleY);
        add.accept(exampleIcon);
        Cursor exampleCursor = new Cursor(exampleY);
        exampleTarget = text(left + 20, exampleCursor, width - 20, 2, Component.empty());
        exampleNative = text(left + 20, exampleCursor, width - 20, 1, Component.empty());
        add.accept(exampleTarget);
        add.accept(exampleNative);

        int buttonY = y + HEIGHT - PADDING - 20 - 20;
        exampleBottom = buttonY - 2;
        // ◀ Listen Practice ▶
        int arrow = 16;
        int gap = 2;
        int half = (width - 2 * arrow - 3 * gap) / 2;
        add.accept(Button.builder(Component.translatable("lingocraft.book.previous"), button -> step(-1))
                .bounds(left, buttonY, arrow, 20).tooltip(Tooltip.create(Component.translatable("lingocraft.book.previous_tooltip"))).build());
        add.accept(Button.builder(Component.translatable("lingocraft.book.listen"), button -> listen())
                .bounds(left + arrow + gap, buttonY, half, 20).build());
        practiceButton = Button.builder(Component.translatable("lingocraft.book.practice"), button -> startPractice())
                .bounds(left + arrow + 2 * gap + half, buttonY, half, 20).build();
        add.accept(Button.builder(Component.translatable("lingocraft.book.next"), button -> step(1))
                .bounds(left + width - arrow, buttonY, arrow, 20).tooltip(Tooltip.create(Component.translatable("lingocraft.book.next_tooltip"))).build());
        add.accept(practiceButton);
        result = new MultiLineTextWidget(left, buttonY + 22, Component.translatable("lingocraft.book.hint").withStyle(ChatFormatting.DARK_GRAY), font)
                .setMaxWidth(width).setMaxRows(2);
        add.accept(result);
        updateExample();
    }

    /**
     * Switches the example to the next or previous item: the items in the inventory, or all items in a fixed random
     * order in creative and when the inventory is empty.
     */
    public void step(int direction) {
        List<Item> items = exampleItems();
        if (items.isEmpty()) {
            return;
        }
        int index = items.indexOf(example.getItem());
        int next = index < 0 ? 0 : Math.floorMod(index + direction, items.size());
        setExample(new ItemStack(items.get(next)));
        showResult(Component.translatable("lingocraft.book.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    private List<Item> exampleItems() {
        LocalPlayer player = minecraft.player;
        if (player != null && !player.hasInfiniteMaterials()) {
            Set<Item> inventory = new LinkedHashSet<>();
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (!stack.isEmpty()) {
                    inventory.add(stack.getItem());
                }
            }
            if (!inventory.isEmpty()) {
                return new ArrayList<>(inventory);
            }
        }
        if (allItems == null) {
            allItems = new ArrayList<>();
            BuiltInRegistries.ITEM.forEach(item -> {
                if (item != Items.AIR) {
                    allItems.add(item);
                }
            });
            Collections.shuffle(allItems, new Random(7));
        }
        return allItems;
    }

    /** The translation key of the example item; for tests. */
    public String exampleKey() {
        return example.getItem().getDescriptionId();
    }

    /** Uses the item of a clicked inventory slot as example. */
    public void setExample(ItemStack stack) {
        if (!stack.isEmpty()) {
            example = stack.copyWithCount(1);
            updateExample();
        }
    }

    private void updateExample() {
        if (exampleTarget == null || exampleNative == null || exampleIcon == null) {
            return;
        }
        exampleIcon.stack = example;
        exampleTarget.setMessage(Component.literal(sentence(LingoCraft.config().targetLanguage)).withStyle(ChatFormatting.GREEN));
        exampleNative.setMessage(Component.literal(sentence(LingoCraft.config().nativeLanguage)).withStyle(ChatFormatting.GRAY));
        // the learned sentence may take two lines; the native one follows it, or is left out if there is no room
        int nativeY = exampleTarget.getY() + exampleTarget.getHeight();
        exampleNative.setY(nativeY);
        exampleNative.visible = nativeY + font.lineHeight <= exampleBottom;
    }

    /** "toma el tronco de roble" in the given language. */
    private String sentence(String language) {
        Language names = language.equals(LingoCraft.config().targetLanguage) ? LingoLanguages.targetLanguage() : LingoLanguages.nativeLanguage();
        String key = example.getItem().getDescriptionId();
        String name = names == null ? key : names.getOrDefault(key);
        return CommandLanguage.of(LingoConfig.shortCode(language))
                .map(commands -> VoiceCommands.takeSentence(language, commands, key, name))
                .orElse(name);
    }

    private void listen() {
        String language = LingoCraft.config().targetLanguage;
        String key = example.getItem().getDescriptionId();
        // whole sentences come with the audio pack; without one, at least the name
        ItemNameSpeaker.play(language, NameAudio.has(language, "take." + key) ? "take." + key : key);
    }

    private void startPractice() {
        if (!VoiceCommands.hasModel()) {
            showResult(Component.translatable("lingocraft.book.no_model").withStyle(ChatFormatting.RED));
            return;
        }
        try {
            recorder = Recorder.start();
            recordingTicks = 0;
            if (practiceButton != null) {
                practiceButton.active = false;
            }
            showResult(Component.translatable("lingocraft.book.practice_listening").withStyle(ChatFormatting.YELLOW));
        } catch (Exception e) {
            showResult(Component.translatable("lingocraft.voice.no_microphone").withStyle(ChatFormatting.RED));
        }
    }

    /** Call every tick while the panel is shown. */
    public void tick() {
        if (recorder != null && ++recordingTicks >= PRACTICE_TICKS) {
            byte[] pcm = recorder.stop();
            recorder = null;
            check(pcm);
        }
    }

    /** Compares a recording with the example sentence. Public for the game tests. */
    public void check(byte[] pcm) {
        String expected = sentence(LingoCraft.config().targetLanguage);
        String expectedKey = example.getItem().getDescriptionId();
        VoiceCommands.recognize(minecraft, pcm).whenComplete((heard, error) -> {
            if (practiceButton != null) {
                practiceButton.active = true;
            }
            boolean correct = heard != null && me.teajay.lingocraft.core.command.TextNormalizer.letters(heard)
                    .equals(me.teajay.lingocraft.core.command.TextNormalizer.letters(expected));
            if (error == null && heard != null) {
                VoiceLog.practice(LingoCraft.config().targetLanguage, pcm, heard, expectedKey, correct);
            }
            if (error != null || heard == null || heard.isBlank()) {
                showResult(Component.translatable("lingocraft.book.practice_nothing").withStyle(ChatFormatting.GRAY));
            } else if (correct) {
                showResult(Component.translatable("lingocraft.book.practice_ok", heard).withStyle(ChatFormatting.GREEN));
            } else {
                showResult(Component.translatable("lingocraft.book.practice_wrong", heard).withStyle(ChatFormatting.RED));
            }
        });
    }

    /** The practice result line; for tests. */
    public String resultText() {
        return result == null ? "" : result.getMessage().getString();
    }

    private void showResult(Component message) {
        if (result != null) {
            result.setMessage(message);
        }
    }

    /** Stops a running recording, e.g. when the screen closes. */
    public void close() {
        if (recorder != null) {
            recorder.stop();
            recorder = null;
        }
    }

    private static String key(String part) {
        return "lingocraft.command." + COMMAND + "." + part;
    }

    private MultiLineTextWidget text(int x, Cursor cursor, int width, int maxRows, Component message) {
        MultiLineTextWidget widget = new MultiLineTextWidget(x, cursor.y, message, font).setMaxWidth(width).setMaxRows(maxRows);
        cursor.y += Math.max(widget.getHeight(), font.lineHeight);
        return widget;
    }

    private static final class Cursor {
        int y;

        Cursor(int y) {
            this.y = y;
        }

        void gap(int pixels) {
            y += pixels;
        }
    }

    /** Dark panel behind the book, like the recipe book. Not clickable. */
    private static final class Background extends AbstractWidget {
        Background(int x, int y) {
            super(x, y, WIDTH, HEIGHT, Component.empty());
            this.active = false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0xF0202020);
            graphics.outline(getX(), getY(), width, height, 0xFF8B6B3D);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    /** The example item as icon. */
    private static final class ItemIcon extends AbstractWidget {
        ItemStack stack = ItemStack.EMPTY;

        ItemIcon(int x, int y) {
            super(x, y, 16, 16, Component.empty());
            this.active = false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            graphics.item(stack, getX(), getY());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }
}
