package com.aetherium.visual.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

@SuppressWarnings("UnstableApiUsage")
public final class LibraryShotTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(10);
        for (int i : new int[] {0, 1, 5, 7, 9, 11, 12, 28, 49}) {
            context.runOnClient(client -> VisualAppearance.cursor = i);
            context.setScreen(() -> new CommerceScreen(null));
            context.waitTicks(16);
            context.getInput().setCursorPos(960, 940);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(4);
            context.takeScreenshot("fx" + (i < 10 ? "0" : "") + i);
        }
        context.runOnClient(client -> VisualAppearance.cursor = -1);
        context.setScreen(() -> new ShopScreen(null));
        context.waitTicks(8);
        context.takeScreenshot("lista-tienda");
        context.setScreen(() -> new AuctionScreen(null));
        context.waitTicks(8);
        context.takeScreenshot("lista-subasta");
        context.setScreen(TitleScreen::new);
        context.waitTicks(5);
    }
}
