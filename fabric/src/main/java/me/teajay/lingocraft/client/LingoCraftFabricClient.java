package me.teajay.lingocraft.client;

import me.teajay.lingocraft.LingoCraft;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

public class LingoCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LingoCraft.initClient();
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> NativeNameTooltip.append(stack, lines));
        ClientTickEvents.END_CLIENT_TICK.register(LingoCraftClient::tick);
    }
}
