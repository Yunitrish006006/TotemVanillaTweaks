package dev.totem.vanillatweaks.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import dev.totem.vanillatweaks.TotemVanillaTweaksClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Exercises real 26.4 slot hover, input dispatch and server sorting. */
@SuppressWarnings("UnstableApiUsage")
public final class ContainerSortClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        var original = context.computeOnClient(client -> new OriginalSettings(
                InputConstants.getKey(TotemVanillaTweaksClient.sortBackpackKey().saveString()),
                client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight()));
        try {
            context.runOnClient(client -> TotemVanillaTweaksClient.sortBackpackKey().setKey(
                    InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_MIDDLE)));
            context.getInput().resizeWindow(1280, 720);
            try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var chest = new SimpleContainer(27);
                chest.setItem(0, new ItemStack(Items.DIRT));
                chest.setItem(1, new ItemStack(Items.APPLE));
                player.getInventory().setItem(9, new ItemStack(Items.DIRT));
                player.getInventory().setItem(10, new ItemStack(Items.APPLE));
                player.openMenu(new SimpleMenuProvider(
                        (id, inventory, ignored) -> ChestMenu.threeRows(id, inventory, chest),
                        Component.literal("Sort test")));
            });
            context.waitForScreen(ContainerScreen.class);
            context.waitFor(client -> client.player.containerMenu.getSlot(0).getItem().is(Items.DIRT)
                    && client.player.containerMenu.getSlot(27).getItem().is(Items.DIRT));

            moveToSlot(context, 0);
            context.getInput().pressKey(options -> TotemVanillaTweaksClient.sortBackpackKey());
            context.waitFor(client -> client.player.containerMenu.getSlot(0).getItem().is(Items.APPLE));
            context.runOnClient(client -> {
                if (!client.player.containerMenu.getSlot(27).getItem().is(Items.DIRT))
                    throw new AssertionError("Chest sort also modified player inventory");
                TotemVanillaTweaksClient.sortBackpackKey().setKey(
                        InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_P));
            });

            moveToSlot(context, 27);
            context.getInput().pressKey(options -> TotemVanillaTweaksClient.sortBackpackKey());
            context.waitFor(client -> client.player.containerMenu.getSlot(27).getItem().is(Items.APPLE));
            context.runOnClient(client -> {
                if (!client.player.containerMenu.getSlot(0).getItem().is(Items.APPLE))
                    throw new AssertionError("Player sort modified chest inventory");
                client.player.closeContainer();
            });
            }
        } finally {
            context.runOnClient(client -> TotemVanillaTweaksClient.sortBackpackKey()
                    .setKey(original.key()));
            context.getInput().resizeWindow(original.width(), original.height());
        }
    }

    private record OriginalSettings(InputConstants.Key key, int width, int height) { }

    private static void moveToSlot(ClientGameTestContext context, int slotIndex) {
        double[] position = context.computeOnClient(client -> {
            var screen = (ContainerScreen) client.gui.screen();
            var slot = screen.getMenu().getSlot(slotIndex);
            double x = (screen.width - 176) / 2.0 + slot.x + 8;
            double y = (screen.height - 168) / 2.0 + slot.y + 8;
            return new double[]{x * client.getWindow().getScreenWidth() / client.getWindow().getGuiScaledWidth(),
                    y * client.getWindow().getScreenHeight() / client.getWindow().getGuiScaledHeight()};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(3);
    }
}
