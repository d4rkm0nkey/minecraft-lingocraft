package me.teajay.lingocraft.test;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.lang.LingoLanguages;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.List;

/**
 * Native language German, learned language Spanish, game language English (the default of the test client).
 */
public class ItemNamesClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            LingoCraft.setConfig(new LingoConfig("de_de", "es_es"));
            LingoLanguages.onLanguageReload(client.getResourceManager());
        });

        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
                assertEquals("Tronco de roble", new ItemStack(Items.OAK_LOG).getHoverName().getString(), "item name in the learned language");
                assertEquals("Mesa de trabajo", new ItemStack(Items.CRAFTING_TABLE).getHoverName().getString(), "block item name in the learned language");
                assertEquals("Durability: 7 / 9", Component.translatable("item.durability", 7, 9).getString(), "UI text stays in the game language");
                assertEquals("Options...", Component.translatable("menu.options").getString(), "menus stay in the game language");

                List<Component> lines = new ItemStack(Items.OAK_LOG).getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.Default.NORMAL);
                List<String> texts = lines.stream().map(Component::getString).toList();
                assertEquals(List.of("el tronco de roble", "Eichenstamm"), texts.subList(0, 2), "tooltip with article and the native name as second line");

                List<String> table = new ItemStack(Items.CRAFTING_TABLE).getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.Default.NORMAL)
                        .stream().map(Component::getString).toList();
                assertEquals("la mesa de trabajo", table.getFirst(), "feminine article");
            });

            // survival inventory: hover the oak log and show the tooltip
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("give @a minecraft:oak_log 16");
            context.waitTicks(10);
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() instanceof InventoryScreen);
            double[] slot = context.computeOnClient(client -> {
                // first hotbar slot; the inventory is 176 x 166 and centred while the recipe book is closed
                int left = (client.gui.screen().width - 176) / 2;
                int top = (client.gui.screen().height - 166) / 2;
                // the mouse works in window coordinates, see MouseHandler
                var window = client.getWindow();
                return new double[]{(left + 16) * (double) window.getScreenWidth() / window.getGuiScaledWidth(),
                        (top + 150) * (double) window.getScreenHeight() / window.getGuiScaledHeight()};
            });
            context.getInput().setCursorPos(slot[0], slot[1]);
            context.waitTicks(5);
            context.takeScreenshot("lingocraft-tooltip");
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() == null);

            world.getServer().runCommand("gamemode creative @a");
            context.waitTicks(10);
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() instanceof CreativeModeInventoryScreen);
            context.getInput().pressKey(options -> options.keyChat);
            context.waitTicks(5);

            assertSearchFinds(context, "eichenst", Items.OAK_LOG);
            context.takeScreenshot("lingocraft-search-native");
            clearSearch(context);
            assertSearchFinds(context, "tronco de rob", Items.OAK_LOG);
            context.takeScreenshot("lingocraft-search-learned");
            clearSearch(context);
            // "Azúcar" without the accent; the id is "sugar", so only the accent free index can find it
            assertSearchFinds(context, "azucar", Items.SUGAR);
        }
    }

    private static void assertSearchFinds(ClientGameTestContext context, String query, Item expected) {
        context.getInput().typeChars(query);
        context.waitFor(client -> searchResults(client).contains(expected), 100);
    }

    private static void clearSearch(ClientGameTestContext context) {
        for (int i = 0; i < 20; i++) {
            context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        }
        context.waitTicks(2);
    }

    private static List<Item> searchResults(Minecraft client) {
        if (!(client.gui.screen() instanceof CreativeModeInventoryScreen screen)) {
            return List.of();
        }
        return screen.getMenu().items.stream().map(ItemStack::getItem).toList();
    }

    private static void assertEquals(Object expected, Object actual, String what) {
        if (!expected.equals(actual)) {
            throw new AssertionError(what + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }
}
