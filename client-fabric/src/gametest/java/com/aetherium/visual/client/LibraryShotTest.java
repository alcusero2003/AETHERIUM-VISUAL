package com.aetherium.visual.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

@SuppressWarnings("UnstableApiUsage")
public final class LibraryShotTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(10);
        context.setScreen(() -> new VisualLibraryScreen(null));
        context.waitTicks(10);
        context.clickScreenButton("Decoración");
        context.waitTicks(10);
        context.takeScreenshot("lista-deco");
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(60);
            for (int i = 0; i < 24; i++) {
                if (i != 6 && i != 7 && i != 8 && i < 20) continue;
                final int n = i;
                context.runOnClient(client -> VisualAppearance.portraitDecoration = n);
                context.setScreen(() -> new MainMenuScreen());
                context.getInput().setCursorPos(230, 280);
                context.waitTicks(17);
                context.takeScreenshot("p" + (n < 10 ? "0" : "") + n);
            }
            context.setScreen(() -> null);
        }
    }
}
