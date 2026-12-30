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

    /** Clic real del ratón sobre el control con ese nombre. */
    private static void click(ClientGameTestContext context, String label) {
        context.waitTicks(2);
        double[] at = context.computeOnClient(client -> {
            for (var child : client.gui.screen().children()) {
                if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget
                        && widget.getMessage().getString().equals(label)) {
                    double scale = client.getWindow().getGuiScale();
                    return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale,
                            (widget.getY() + widget.getHeight() / 2.0) * scale};
                }
            }
            throw new AssertionError("no está el control " + label);
        });
        context.getInput().setCursorPos(at[0], at[1]);
        context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1920, 1017);
        context.waitTicks(10);
        context.setScreen(() -> new VisualLibraryScreen(null));
        context.getInput().setCursorPos(30, 30);
        shot(context, "lib-fondos");
        click(context, "Ratón");
        shot(context, "lib-raton");
        click(context, "Conejita");
        context.getInput().setCursorPos(960, 600);
        context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        context.takeScreenshot("clic-conejita");
        boolean visible = context.computeOnClient(client -> SDLMouse.SDL_CursorVisible());
        if (visible) throw new AssertionError("el puntero del sistema sigue visible");
        for (int i = 0; i < 12; i++) { context.getInput().scroll(-1); context.waitTicks(1); }
        shot(context, "lib-raton-abajo");
        click(context, "Fénix");
        context.getInput().setCursorPos(960, 560);
        context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        context.takeScreenshot("clic-fenix");
        click(context, "Temas");
        shot(context, "lib-temas");
        click(context, "Decoración");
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
        click(context, "▶");
        click(context, "▶");
        shot(context, "angosta-derecha");

        // Con "Flecha normal" vuelve el puntero del sistema
        context.runOnClient(client -> VisualAppearance.cursor = -1);
        context.waitTicks(5);
        if (!context.computeOnClient(client -> SDLMouse.SDL_CursorVisible())) throw new AssertionError("no volvió el puntero");
        context.setScreen(TitleScreen::new);
        context.waitTicks(5);
    }
}
