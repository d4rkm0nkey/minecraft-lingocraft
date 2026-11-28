package me.teajay.lingocraft.client;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.client.gui.LanguageSetupScreen;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@Mod(value = LingoCraft.MOD_ID, dist = Dist.CLIENT)
public class LingoCraftNeoForgeClient {
    public LingoCraftNeoForgeClient(ModContainer container) {
        LingoCraft.initClient();
        container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> new LanguageSetupScreen(parent));
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> NativeNameTooltip.append(event.getItemStack(), event.getToolTip()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> LingoCraftClient.tick(Minecraft.getInstance()));
    }
}
