package com.aetherium.visual.client;

import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Adornos del retrato, dibujados con rectángulos (sin texturas). */
final class PortraitDecoration {
    private static final int GOLD = 0xFFF2CF7A;

    private PortraitDecoration() {}

    /** headY es la parte superior de la cabeza; radius el tamaño del retrato. */
    static void draw(GuiGraphicsExtractor context, int centerX, int centerY, int headY, int radius) {
        switch (VisualAppearance.portraitDecoration) {
            case 0 -> astral(context, centerX, centerY, radius);
            case 1 -> crown(context, centerX, headY - 3);
            case 2 -> constellation(context, centerX, centerY, radius);
            case 3 -> laurel(context, centerX, centerY, radius);
            default -> { }
        }
    }

    private static void astral(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        double time = Util.getMillis() / 1000.0;
        for (int i = 0; i < 8; i++) {
            double angle = time * 0.3 + i * Math.PI / 4.0;
            int x = centerX + (int) (Math.cos(angle) * radius * 0.85);
            int y = centerY + (int) (Math.sin(angle) * radius * 0.85);
            diamond(context, x, y, i % 2 == 0 ? 3 : 2, VisualAppearance.accent());
        }
    }

    private static void crown(GuiGraphicsExtractor context, int centerX, int bottomY) {
        context.fill(centerX - 9, bottomY - 3, centerX + 10, bottomY, GOLD);
        for (int point = -1; point <= 1; point++) {
            int x = centerX + point * 7;
            int height = point == 0 ? 8 : 6;
            for (int row = 0; row < height; row++) {
                int half = row * 3 / height;
                context.fill(x - half, bottomY - 3 - height + row, x + half + 1, bottomY - 2 - height + row, GOLD);
            }
            diamond(context, x, bottomY - 4 - height, 1, VisualAppearance.accent());
        }
    }

    private static void constellation(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        float[][] stars = {{-.85F, -.35F}, {-.55F, -.75F}, {-.1F, -.9F}, {.45F, -.7F}, {.85F, -.25F}, {.7F, .3F}};
        for (int i = 0; i < stars.length; i++) {
            int x = centerX + (int) (stars[i][0] * radius);
            int y = centerY + (int) (stars[i][1] * radius);
            if (i + 1 < stars.length) {
                for (int step = 1; step < 8; step++) {
                    int px = x + (int) ((stars[i + 1][0] - stars[i][0]) * radius * step / 8);
                    int py = y + (int) ((stars[i + 1][1] - stars[i][1]) * radius * step / 8);
                    context.fill(px, py, px + 1, py + 1, 0xAAFFFFFF);
                }
            }
            diamond(context, x, y, 2, GOLD);
        }
    }

    private static void laurel(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 8; i++) {
                double angle = Math.toRadians(100 + i * 17);
                int x = centerX + side * (int) (-Math.cos(angle) * radius * 0.8);
                int y = centerY + (int) (Math.sin(angle) * radius * 0.8);
                diamond(context, x, y, 3, i % 2 == 0 ? 0xFF8FCB7A : 0xFF5F9A57);
            }
        }
    }

    private static void diamond(GuiGraphicsExtractor context, int x, int y, int size, int color) {
        for (int dy = -size; dy <= size; dy++) {
            int half = size - Math.abs(dy);
            context.fill(x - half, y + dy, x + half + 1, y + dy + 1, color);
        }
    }
}
