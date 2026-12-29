package com.aetherium.visual.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

@SuppressWarnings("UnstableApiUsage")
public final class CommerceShotTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        int[][] sizes = {{1920, 1080}, {1280, 720}, {854, 480}, {1024, 768}, {2560, 1080}};
        for (int[] size : sizes) {
            context.getInput().resizeWindow(size[0], size[1]);
            context.waitTicks(10);
            context.setScreen(() -> new CommerceScreen(null));
            context.waitTicks(20);
            context.getInput().setCursorPos(5, 5);
            context.waitTicks(3);
            context.takeScreenshot("comercio-" + size[0] + "x" + size[1]);
            // Ratón sobre el tercer emblema (mercado de jugadores)
            context.getInput().setCursorPos(size[0] * 68 / 100.0, size[1] * 33 / 100.0);
            context.waitTicks(5);
            context.takeScreenshot("hover-" + size[0] + "x" + size[1]);
        }
        // Texto de ayuda más largo (tienda y subastas) en pantalla chica
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(10);
        context.setScreen(() -> new CommerceScreen(null));
        context.waitTicks(10);
        context.getInput().setCursorPos(854 * 32 / 100.0, 480 * 33 / 100.0);
        context.waitTicks(5);
        context.takeScreenshot("largo-tienda");
        context.getInput().setCursorPos(854 * 50 / 100.0, 480 * 33 / 100.0);
        context.waitTicks(5);
        context.takeScreenshot("largo-subastas");
        // Escala de interfaz 2 en 1080p: aparece la ilustración de la diosa
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(client -> client.options.guiScale().set(2));
        context.waitTicks(10);
        context.setScreen(() -> new CommerceScreen(null));
        context.waitTicks(10);
        context.getInput().setCursorPos(1920 * 50 / 100.0, 1080 * 33 / 100.0);
        context.waitTicks(5);
        context.takeScreenshot("escala2");
        context.setScreen(TitleScreen::new);
        context.waitTicks(5);
    }
}
