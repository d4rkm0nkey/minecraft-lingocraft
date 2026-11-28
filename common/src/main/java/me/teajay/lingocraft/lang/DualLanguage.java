package me.teajay.lingocraft.lang;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.Set;

/**
 * The game language, except for item and block names: those come from the language the player learns.
 * <p>
 * Only the exact name keys of registered items and blocks are redirected. Other {@code item.*} keys such as
 * {@code item.durability} are UI text and stay in the game language.
 */
public final class DualLanguage extends Language {
    private final Language game;
    private final Language target;
    private final Set<String> nameKeys;

    public DualLanguage(Language game, Language target, Set<String> nameKeys) {
        this.game = game;
        this.target = target;
        this.nameKeys = nameKeys;
    }

    public Language game() {
        return game;
    }

    @Override
    public String getOrDefault(String key, String defaultValue) {
        if (nameKeys.contains(key) && target.has(key)) {
            return target.getOrDefault(key, defaultValue);
        }
        return game.getOrDefault(key, defaultValue);
    }

    @Override
    public boolean has(String key) {
        return game.has(key) || nameKeys.contains(key) && target.has(key);
    }

    @Override
    public boolean isDefaultRightToLeft() {
        return game.isDefaultRightToLeft();
    }

    @Override
    public FormattedCharSequence getVisualOrder(FormattedText logicalOrderText) {
        return game.getVisualOrder(logicalOrderText);
    }
}
