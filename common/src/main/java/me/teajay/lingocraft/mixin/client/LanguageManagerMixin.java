package me.teajay.lingocraft.mixin.client;

import me.teajay.lingocraft.lang.LingoLanguages;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After the game loaded its language, wrap it so item names come from the learned language.
 */
@Mixin(LanguageManager.class)
public abstract class LanguageManagerMixin {
    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void lingocraft$wrapLanguage(ResourceManager resourceManager, CallbackInfo ci) {
        LingoLanguages.onLanguageReload(resourceManager);
    }
}
