package me.teajay.lingocraft.client;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.grammar.Articles;
import me.teajay.lingocraft.lang.Genders;
import me.teajay.lingocraft.lang.LingoLanguages;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Puts the article before the item name ("el tronco de roble") and adds the name in the native language as second
 * tooltip line.
 * <p>
 * The creative search and the recipe book search index all tooltip lines, so this line also makes both
 * searches work with the native name.
 */
public final class NativeNameTooltip {
    private NativeNameTooltip() {
    }

    public static void append(ItemStack stack, List<Component> lines) {
        Language nativeLanguage = LingoLanguages.nativeLanguage();
        if (nativeLanguage == null || lines.isEmpty() || stack.has(DataComponents.CUSTOM_NAME)) {
            return;
        }
        Component itemName = stack.get(DataComponents.ITEM_NAME);
        if (itemName == null || !(itemName.getContents() instanceof TranslatableContents translatable)) {
            return;
        }
        String key = translatable.getKey();
        String targetName = itemName.getString();
        Component first = lines.getFirst();
        if (!LingoCraft.config().targetLanguage.equals("en_us")) {
            Genders.withArticle(LingoCraft.config().targetLanguage, key, targetName, Articles.Case.NOMINATIVE)
                    .filter(withArticle -> first.getString().equals(targetName))
                    .ifPresent(withArticle -> lines.set(0, Component.literal(withArticle).withStyle(first.getStyle())));
        }
        if (!nativeLanguage.has(key)) {
            return;
        }
        String nativeName = nativeLanguage.getOrDefault(key);
        if (nativeName.equals(targetName)) {
            return;
        }
        lines.add(1, Component.literal(nativeName).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
