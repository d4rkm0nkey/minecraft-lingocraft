package me.teajay.lingocraft.client;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.client.gui.book.CommandBookKey;
import me.teajay.lingocraft.voice.VoiceCommands;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

public class LingoCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LingoCraft.initClient();
        KeyMappingHelper.registerKeyMapping(VoiceCommands.PUSH_TO_TALK);
        KeyMappingHelper.registerKeyMapping(CommandBookKey.KEY);
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> NativeNameTooltip.append(stack, lines));
        ClientTickEvents.END_CLIENT_TICK.register(LingoCraftClient::tick);
    }
}
