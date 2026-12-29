package com.aetherium.auth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;

final class WelcomeScreen extends AuthScreen {
    WelcomeScreen() {
        super("welcome", "Bienvenido");
    }

    @Override
    protected void init() {
        hotspot(466, 718, 800, 776, "Registrarse", () -> open(new RegisterScreen()));
        hotspot(878, 718, 1210, 776, "Logearse", () -> open(new LoginScreen()));
        // Sale del servidor y vuelve a la lista de multijugador.
        hotspot(30, 815, 310, 905, "Desconectarse",
                () -> minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        // El botón va debajo del brillo de selección, que dibuja la clase base.
        int width = px(310) - px(30);
        int height = py(905) - py(815);
        graphics.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath("aetherium_auth", "textures/exit.png"),
                px(30), py(815), 0.0F, 0.0F, width, height, width, height);
        super.extractRenderState(graphics);
    }
}
