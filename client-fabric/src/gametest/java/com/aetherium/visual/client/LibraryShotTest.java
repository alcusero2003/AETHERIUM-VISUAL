package com.aetherium.visual.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import org.lwjgl.sdl.SDLMouse;

@SuppressWarnings("UnstableApiUsage")
public final class LibraryShotTest implements FabricClientGameTest {
    private static void shot(ClientGameTestContext context, String name) {
        context.waitTicks(6);
        context.takeScreenshot(name);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(10);
        context.setScreen(() -> new VisualLibraryScreen(null));
        context.getInput().setCursorPos(30, 30);
        shot(context, "lib-fondos");
        context.clickScreenButton("Ratón");
        shot(context, "lib-raton");
        context.clickScreenButton("Conejita");
        context.getInput().setCursorPos(960, 600);
        context.getInput().pressMouse(0);
        context.waitTicks(3);
        context.takeScreenshot("clic-conejita");
        boolean visible = context.computeOnClient(client -> SDLMouse.SDL_CursorVisible());
        if (visible) throw new AssertionError("el puntero del sistema sigue visible");
        for (int i = 0; i < 12; i++) { context.getInput().scroll(-1); context.waitTicks(1); }
        shot(context, "lib-raton-abajo");
        context.clickScreenButton("Fénix");
        context.getInput().setCursorPos(960, 560);
        context.getInput().pressMouse(0);
        context.waitTicks(3);
        context.takeScreenshot("clic-fenix");
        context.clickScreenButton("Temas");
        shot(context, "lib-temas");
        context.clickScreenButton("Decoración");
        shot(context, "lib-deco");

        context.setScreen(() -> new CommerceScreen(null));
        context.getInput().setCursorPos(700, 700);
        shot(context, "comercio");
        context.setScreen(() -> new ShopScreen(null));
        shot(context, "tienda");
        context.setScreen(() -> new AuctionScreen(null));
        shot(context, "subasta");
        context.setScreen(() -> new MenuSectionScreen(null, "market", "Mercado de jugadores", null));
        shot(context, "mercado");

        // Pantalla angosta: la tira de botones se desplaza
        context.getInput().resizeWindow(1024, 768);
        context.setScreen(() -> new VisualLibraryScreen(null));
        context.getInput().setCursorPos(30, 30);
        shot(context, "angosta");
        context.clickScreenButton("▶");
        context.clickScreenButton("▶");
        shot(context, "angosta-derecha");

        // Con "Flecha normal" vuelve el puntero del sistema
        context.runOnClient(client -> VisualAppearance.cursor = -1);
        context.waitTicks(5);
        if (!context.computeOnClient(client -> SDLMouse.SDL_CursorVisible())) throw new AssertionError("no volvió el puntero");
        context.setScreen(TitleScreen::new);
        context.waitTicks(5);
    }
}
