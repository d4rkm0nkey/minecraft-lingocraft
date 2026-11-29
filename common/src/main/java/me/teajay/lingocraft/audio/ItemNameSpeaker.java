package me.teajay.lingocraft.audio;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.speech.SpeechThrottle;
import me.teajay.lingocraft.core.grammar.Articles;
import me.teajay.lingocraft.lang.Genders;
import me.teajay.lingocraft.lang.LingoLanguages;
import me.teajay.lingocraft.speech.Speech;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Reads the name of the selected hotbar item aloud in the learned language with {@link Speech}, throttled by
 * {@link SpeechThrottle}.
 * Plays in the "Voice/Speech" sound category, so the vanilla slider controls the volume.
 */
public final class ItemNameSpeaker {
    private static final SpeechThrottle THROTTLE = new SpeechThrottle();
    private static @Nullable SoundInstance current;
    /** Last checked name and whether it can be spoken, so the file system is asked only when the item changes. */
    private static @Nullable String checkedKey;
    private static boolean checkedHasAudio;
    private static @Nullable String lastText;

    private ItemNameSpeaker() {
    }

    public static void tick(Minecraft client) {
        LingoConfig config = LingoCraft.config();
        long now = System.currentTimeMillis();
        String key = null;
        if (config.isConfigured() && config.speakItemNames() && client.player != null) {
            key = nameKey(client.player.getInventory().getSelectedItem());
            if (key != null && !hasAudio(config.targetLanguage, key)) {
                key = null;
            }
        }
        THROTTLE.select(key, now);
        THROTTLE.poll(now).ifPresent(name -> play(config.targetLanguage, name));
    }

    private static boolean hasAudio(String language, String key) {
        String id = language + "/" + key;
        if (!id.equals(checkedKey)) {
            checkedKey = id;
            checkedHasAudio = Speech.available(language);
        }
        return checkedHasAudio;
    }

    /** Forgets which names can be spoken, e.g. after a voice was installed. */
    public static void refresh() {
        checkedKey = null;
    }

    /** Translation key of the item name, or null for an empty or renamed stack. */
    public static @Nullable String nameKey(ItemStack stack) {
        if (stack.isEmpty() || stack.has(DataComponents.CUSTOM_NAME)) {
            return null;
        }
        Component name = stack.get(DataComponents.ITEM_NAME);
        return name != null && name.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : null;
    }

    /** Whether a name is playing right now. */
    public static boolean isSpeaking() {
        return current != null && Minecraft.getInstance().getSoundManager().isActive(current);
    }

    /** The text of the last name spoken, or null; for tests. */
    public static @Nullable String lastText() {
        return lastText;
    }

    /** "el tronco de roble" in the learned language; without known gender just the name. */
    static String spokenName(String language, String key) {
        Language names = LingoLanguages.targetLanguage();
        String name = names == null ? key : names.getOrDefault(key);
        return language.equals("en_us") ? name : Genders.withArticle(language, key, name, Articles.Case.NOMINATIVE).orElse(name);
    }

    /** The id of the last name played, or null. */
    public static @Nullable Identifier lastPlayed() {
        return current == null ? null : current.getIdentifier();
    }

    /** Speaks a name now, with its article if the gender is known ("el tronco de roble"), and stops what is playing. */
    public static void play(String language, String key) {
        String text = spokenName(language, key);
        lastText = text;
        Speech.say(language, text);
    }

    /** Plays any sound of this mod, e.g. a {@link GeneratedSounds generated} one, and stops the one that is playing. */
    public static void playSound(Identifier id) {
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        if (current != null) {
            sounds.stop(current);
        }
        current = new NameSound(id);
        sounds.play(current);
    }

    private static final class NameSound extends AbstractSoundInstance {
        NameSound(Identifier id) {
            super(id, SoundSource.VOICE, RandomSource.create());
            this.relative = true;
            this.attenuation = Attenuation.NONE;
        }

        @Override
        public WeighedSoundEvents getOrResolve(SoundManager soundManager) {
            this.sound = new Sound(identifier, ConstantFloat.of(1.0f), ConstantFloat.of(1.0f), 1, Sound.Type.FILE, false, false, 16);
            this.soundEvent = new WeighedSoundEvents(identifier, null);
            return soundEvent;
        }
    }
}
