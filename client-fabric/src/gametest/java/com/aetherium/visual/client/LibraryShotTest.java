package com.aetherium.visual.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

@SuppressWarnings("UnstableApiUsage")
public final class LibraryShotTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(10);
        context.setScreen(() -> new VisualLibraryScreen(null));
        context.waitTicks(20);
        context.clickScreenButton("Temas");
        context.waitTicks(5);
        context.takeScreenshot("temas-1");
        for (int i = 0; i < 6; i++) context.clickScreenButton("▼");
        context.waitTicks(5);
        context.takeScreenshot("temas-2");
        for (int i = 0; i < 12; i++) {
            try { context.clickScreenButton("▼"); } catch (AssertionError ignored) { break; }
        }
        context.waitTicks(5);
        context.takeScreenshot("temas-3");
        context.clickScreenButton("Decoración");
        context.waitTicks(10);
        context.takeScreenshot("deco-1");
        // La rueda del ratón también desplaza
        context.getInput().setCursorPos(960, 500);
        for (int i = 0; i < 5; i++) { context.getInput().scroll(-1); context.waitTicks(2); }
        context.waitTicks(5);
        context.takeScreenshot("deco-2");
        context.clickScreenButton("Fondos");
        context.waitTicks(10);
        context.takeScreenshot("fondos");

        // Todos los patrones alrededor de la interfaz, con colores distintos
        for (int i = 0; i < 20; i++) {
            final int n = i;
            context.runOnClient(client -> {
                VisualAppearance.borderPattern = n;
                VisualAppearance.theme = (n + 5) % VisualAppearance.themeCount();
            });
            context.setScreen(() -> new CommerceScreen(null));
            context.waitTicks(3);
            if (i % 2 == 0 || i == 5 || i == 11) context.takeScreenshot("borde-" + i);
        }
        context.runOnClient(client -> { VisualAppearance.borderPattern = 4; VisualAppearance.theme = 9; });
        context.setScreen(() -> new MainMenuScreen());
        context.waitTicks(10);
        context.takeScreenshot("menu");
        context.setScreen(TitleScreen::new);
        context.waitTicks(5);
    }
}
