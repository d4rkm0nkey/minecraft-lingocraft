package me.teajay.lingocraft.mixin.client;

import com.mojang.blaze3d.audio.SoundBuffer;
import me.teajay.lingocraft.audio.GeneratedSounds;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/**
 * Hands sounds generated at runtime ({@link GeneratedSounds}, speech synthesis) to the sound engine. They are not put
 * into the vanilla cache; {@code Speech} keeps the recent ones itself.
 */
@Mixin(SoundBufferLibrary.class)
public abstract class SoundBufferLibraryMixin {
    @Inject(method = "getCompleteBuffer", at = @At("HEAD"), cancellable = true)
    private void lingocraft$loadGenerated(Identifier location, CallbackInfoReturnable<CompletableFuture<SoundBuffer>> cir) {
        if (GeneratedSounds.isGenerated(location)) {
            cir.setReturnValue(GeneratedSounds.buffer(location).map(CompletableFuture::completedFuture)
                    .orElseGet(() -> CompletableFuture.failedFuture(new IOException("Unknown generated sound " + location))));
        }
    }
}
