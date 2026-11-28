package me.teajay.lingocraft.client;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.client.gui.LanguageSetupScreen;
import me.teajay.lingocraft.client.gui.book.CommandBookKey;
import me.teajay.lingocraft.voice.VoiceCommands;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@Mod(value = LingoCraft.MOD_ID, dist = Dist.CLIENT)
public class LingoCraftNeoForgeClient {
    public LingoCraftNeoForgeClient(ModContainer container, IEventBus modBus) {
        LingoCraft.initClient();
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(VoiceCommands.CATEGORY);
            event.register(VoiceCommands.PUSH_TO_TALK);
            event.register(CommandBookKey.KEY);
        });
        container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> new LanguageSetupScreen(parent));
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> NativeNameTooltip.append(event.getItemStack(), event.getToolTip()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> LingoCraftClient.tick(Minecraft.getInstance()));
    }
}
