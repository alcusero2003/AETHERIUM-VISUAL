package com.aetherium.auth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Pantalla de carga: barra y porcentaje animados, y consejos arriba a la derecha. */
final class LoadingScreen extends AuthScreen {
    LoadingScreen() {
        super("loading", "Cargando");
    }

    @Override
    protected void init() {}

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        Loading.shown();
        float progress = Loading.progress();

        // Barra: se descubre de izquierda a derecha.
        int x = px(480);
        int y = py(779);
        int full = px(1200) - x;
        int height = py(798) - y;
        int filled = Math.round(full * progress);
        if (filled > 0) {
            graphics.blit(GuiPipeline.TEXTURED, texture("loading_bar"), x, y, 0.0F, 0.0F, filled, height, full, height);
            if (progress < 1.0F) graphics.fill(x + filled - 1, y + 1, x + filled, y + height - 1, 0xC0FFFFFF);
        }

        // Porcentaje, en el lugar del número dibujado en la imagen original.
        String percent = (int) (progress * 100) + "%";
        float scale = (py(763) - py(729)) / 7.0F;
        graphics.pose().pushMatrix();
        graphics.pose().translate(px(836), py(729));
        graphics.pose().scale(scale, scale);
        int left = -font.width(percent) / 2;
        for (int[] glow : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            graphics.text(font, percent, left + glow[0], glow[1], 0xFF5A14C8, false);
        }
        graphics.text(font, percent, left, 0, 0xFFFFFFFF, false);
        graphics.pose().popMatrix();

        // Consejo actual, cuadrado y pegado a la esquina superior derecha.
        int side = py(340);
        int margin = py(12);
        graphics.blit(GuiPipeline.TEXTURED, texture("tip" + Loading.tip()),
                width - side - margin, margin, 0.0F, 0.0F, side, side, side, side);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("aetherium_auth", "textures/" + name + ".png");
    }
}
