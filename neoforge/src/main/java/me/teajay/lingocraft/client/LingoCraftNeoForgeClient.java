package me.teajay.lingocraft.client;

import me.teajay.lingocraft.LingoCraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@Mod(value = LingoCraft.MOD_ID, dist = Dist.CLIENT)
public class LingoCraftNeoForgeClient {
    public LingoCraftNeoForgeClient() {
        LingoCraft.initClient();
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> NativeNameTooltip.append(event.getItemStack(), event.getToolTip()));
    }
}
