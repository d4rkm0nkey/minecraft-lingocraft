package me.teajay.lingocraft.voice;

import com.mojang.blaze3d.platform.InputConstants;
import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.command.CommandLanguage;
import me.teajay.lingocraft.core.command.CommandMatcher;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.core.grammar.Articles;
import me.teajay.lingocraft.data.LanguageDownloads;
import me.teajay.lingocraft.lang.Genders;
import me.teajay.lingocraft.speech.SpeechRecognizer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Push-to-talk voice commands. While the key is held the microphone records; on release the recording is
 * recognised in the learned language, the command is matched and executed, and the action bar shows what was
 * heard and the correct sentence.
 */
public final class VoiceCommands {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(LingoCraft.id("lingocraft"));
    public static final KeyMapping PUSH_TO_TALK = new KeyMapping("key.lingocraft.push_to_talk", InputConstants.KEY_V, CATEGORY);

    /** One thread for all recognition, so the native Vosk objects are only used from one place. */
    private static final ExecutorService RECOGNITION = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "LingoCraft Speech");
        thread.setDaemon(true);
        return thread;
    });

    private static @Nullable Recorder recorder;
    private static @Nullable SpeechRecognizer recognizer;
    private static String recognizerLanguage = "";
    private static boolean busy;
    private static @Nullable Component lastFeedback;

    private VoiceCommands() {
    }

    public static void tick(Minecraft client) {
        boolean down = PUSH_TO_TALK.isDown() && client.gui.screen() == null && client.player != null;
        if (down && recorder == null && !busy) {
            start(client);
        } else if (!down && recorder != null) {
            byte[] pcm = recorder.stop();
            recorder = null;
            process(client, pcm);
        }
    }

    private static void start(Minecraft client) {
        LingoConfig config = LingoCraft.config();
        if (!config.isConfigured()) {
            return;
        }
        if (model(config.targetLanguage).isEmpty()) {
            feedback(client, Component.translatable("lingocraft.voice.no_model").withStyle(ChatFormatting.RED));
            return;
        }
        try {
            recorder = Recorder.start();
            feedback(client, Component.translatable("lingocraft.voice.listening").withStyle(ChatFormatting.YELLOW));
        } catch (Exception e) {
            LingoCraft.LOG.warn("Could not open the microphone", e);
            feedback(client, Component.translatable("lingocraft.voice.no_microphone").withStyle(ChatFormatting.RED));
        }
    }

    /** Recognises a recording in the learned language, e.g. for practising in the command book. Completes on the client thread. */
    public static CompletableFuture<String> recognize(Minecraft client, byte[] pcm) {
        String language = LingoCraft.config().targetLanguage;
        Optional<Path> model = model(language);
        if (model.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalStateException("No speech model for " + language));
        }
        return CompletableFuture.supplyAsync(() -> recognize(language, model.get(), pcm), RECOGNITION)
                .thenApplyAsync(heard -> heard, client);
    }

    /** Whether the speech model of the learned language is installed. */
    public static boolean hasModel() {
        return LingoCraft.config().isConfigured() && model(LingoCraft.config().targetLanguage).isPresent();
    }

    /** Recognises a recording and runs the command. Public for the game tests, which use audio files instead of a microphone. */
    public static CompletableFuture<Void> process(Minecraft client, byte[] pcm) {
        String language = LingoCraft.config().targetLanguage;
        Optional<Path> model = model(language);
        if (model.isEmpty()) {
            LingoCraft.LOG.warn("No speech model installed for {}", language);
            return CompletableFuture.completedFuture(null);
        }
        busy = true;
        return CompletableFuture.supplyAsync(() -> recognize(language, model.get(), pcm), RECOGNITION)
                .thenAcceptAsync(heard -> {
                    busy = false;
                    run(client, language, heard, pcm);
                }, client)
                .exceptionally(e -> {
                    busy = false;
                    LingoCraft.LOG.error("Voice command failed", e);
                    return null;
                });
    }

    private static synchronized String recognize(String language, Path model, byte[] pcm) {
        try {
            if (recognizer == null || !recognizerLanguage.equals(language)) {
                if (recognizer != null) {
                    recognizer.close();
                }
                recognizer = new SpeechRecognizer(model);
                recognizerLanguage = language;
            }
            String heard = recognizer.recognize(pcm);
            LingoCraft.LOG.debug("Recognised '{}'", heard);
            return heard;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void run(Minecraft client, String language, String heard, byte[] pcm) {
        LocalPlayer player = client.player;
        Optional<CommandLanguage> commands = CommandLanguage.of(LingoConfig.shortCode(language));
        if (player == null || commands.isEmpty()) {
            return;
        }
        if (heard.isBlank()) {
            feedback(client, Component.translatable("lingocraft.voice.nothing_heard").withStyle(ChatFormatting.GRAY));
            return;
        }
        CommandMatcher matcher = new CommandMatcher(commands.get());
        Map<Candidate, String> inventory = inventoryCandidates(player);
        CommandMatcher.Result<Candidate> result = matcher.match(heard, inventory);
        if (result instanceof CommandMatcher.Result.NotUnderstood<Candidate> && player.hasInfiniteMaterials()) {
            result = matcher.match(heard, allItems());
        }
        VoiceLog.command(language, player.hasInfiniteMaterials(), pcm, heard, result, inventory.keySet());
        switch (result) {
            case CommandMatcher.Result.Match<Candidate> match -> take(client, commands.get(), heard, match);
            case CommandMatcher.Result.Unclear<Candidate> unclear -> feedback(client,
                    Component.translatable("lingocraft.voice.unclear", quote(heard), unclear.first(), unclear.second()).withStyle(ChatFormatting.GOLD));
            case CommandMatcher.Result.NotUnderstood<Candidate> notUnderstood -> {
                Component message = matcher.match(heard, allItems()) instanceof CommandMatcher.Result.Match<Candidate> elsewhere
                        ? Component.translatable("lingocraft.voice.not_in_inventory", quote(heard), elsewhere.name())
                        : Component.translatable("lingocraft.voice.not_understood", quote(heard));
                feedback(client, message.copy().withStyle(ChatFormatting.RED));
            }
        }
    }

    private static void take(Minecraft client, CommandLanguage commands, String heard, CommandMatcher.Result.Match<Candidate> match) {
        Candidate item = match.item();
        boolean done = TakeCommand.execute(client, item.slot(), item.item(), match.quantity());
        Component message = Component.literal(quote(heard)).append(done ? " ✔" : " ✘");
        // with an amount the noun is plural, which the book does not teach yet; only correct sentences without one
        if (match.quantity().isEmpty()) {
            String correct = correctSentence(commands, item);
            if (!TextMatches.same(heard, correct)) {
                message = message.copy().append(Component.literal("  → " + correct).withStyle(ChatFormatting.AQUA));
            }
        }
        feedback(client, message.copy().withStyle(done ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    /** The sentence as the command book teaches it: "toma el tronco de roble". */
    static String correctSentence(CommandLanguage commands, Candidate item) {
        return takeSentence(LingoCraft.config().targetLanguage, commands, item.key(), item.name());
    }

    /** "nimm den Eichenstamm"; without known gender "nimm Eichenstamm". */
    public static String takeSentence(String language, CommandLanguage commands, String key, String name) {
        String object = Genders.withArticle(language, key, name, Articles.Case.ACCUSATIVE).orElse(name);
        return commands.takeVerbs().getFirst() + " " + object;
    }

    /** Items in the inventory, hotbar first; equal names keep their first slot. */
    private static Map<Candidate, String> inventoryCandidates(LocalPlayer player) {
        Map<String, Candidate> byName = new LinkedHashMap<>();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                String name = stack.getHoverName().getString();
                byName.putIfAbsent(name, new Candidate(slot, stack.getItem(), stack.getItem().getDescriptionId(), name));
            }
        }
        Map<Candidate, String> candidates = new LinkedHashMap<>();
        byName.values().forEach(candidate -> candidates.put(candidate, candidate.name()));
        return candidates;
    }

    private static Map<Candidate, String> allItems() {
        Map<Candidate, String> candidates = new LinkedHashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.AIR) {
                String name = Component.translatable(item.getDescriptionId()).getString();
                candidates.put(new Candidate(-1, item, item.getDescriptionId(), name), name);
            }
        }
        return candidates;
    }

    private static Optional<Path> model(String language) {
        return LanguageData.find(language, LanguageData.Kind.SPEECH_MODEL).flatMap(LanguageDownloads::installed);
    }

    private static String quote(String text) {
        return "\"" + text + "\"";
    }

    private static void feedback(Minecraft client, Component message) {
        LingoCraft.LOG.info("Voice command: {}", message.getString());
        lastFeedback = message;
        client.gui.hud.setOverlayMessage(message, false);
    }

    /** The last message shown in the action bar; for tests. */
    public static @Nullable Component lastFeedback() {
        return lastFeedback;
    }

    /**
     * @param slot inventory slot, -1 if the player does not have the item
     * @param key  translation key of the item name
     * @param name the name in the learned language
     */
    record Candidate(int slot, Item item, String key, String name) {
    }
}
