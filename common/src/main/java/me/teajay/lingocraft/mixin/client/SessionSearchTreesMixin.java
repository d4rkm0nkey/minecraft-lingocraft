package me.teajay.lingocraft.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.text.Normalizer;
import java.util.stream.Stream;

/**
 * Indexes every tooltip line a second time without accents, so the creative and recipe book search find
 * "Pistón" when the player types "piston" and "Bûche" for "buche".
 */
@Mixin(SessionSearchTrees.class)
public abstract class SessionSearchTreesMixin {
    @ModifyReturnValue(method = "getTooltipLines", at = @At("RETURN"))
    private static Stream<String> lingocraft$withoutAccents(Stream<String> lines) {
        return lines.flatMap(line -> {
            String plain = Normalizer.normalize(line, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
            return plain.equals(line) ? Stream.of(line) : Stream.of(line, plain);
        });
    }
}
