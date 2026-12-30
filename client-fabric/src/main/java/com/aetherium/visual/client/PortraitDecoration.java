package com.aetherium.visual.client;

import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Adornos del retrato, dibujados con rectángulos (sin texturas). */
final class PortraitDecoration {
    private static final int GOLD = 0xFFF2CF7A;

    private PortraitDecoration() {}

    /** headY es la parte superior de la cabeza; radius el tamaño del retrato. */
    static void draw(GuiGraphicsExtractor context, int centerX, int centerY, int headY, int radius) {
        draw(context, Season.decoration(VisualAppearance.portraitDecoration), centerX, centerY, headY, radius);
    }

    /** También se usa para las miniaturas de la Biblioteca Visual. */
    static void draw(GuiGraphicsExtractor context, int type, int centerX, int centerY, int headY, int radius) {
        switch (type) {
            case 0 -> astral(context, centerX, centerY, radius);
            case 1 -> crown(context, centerX, headY - 3);
            case 2 -> constellation(context, centerX, centerY, radius);
            case 3 -> laurel(context, centerX, centerY, radius);
            case 5 -> halo(context, centerX, headY - 6, radius);
            case 6 -> wings(context, centerX, centerY, radius, 0xFFF4F6FF, 0xFFC9D4F5, false);
            case 7 -> wings(context, centerX, centerY, radius, 0xFF8E2438, 0xFF4A1020, true);
            case 8 -> horns(context, centerX, headY, radius);
            case 9 -> catEars(context, centerX, headY, radius);
            case 10 -> bunnyEars(context, centerX, headY, radius);
            case 11 -> flames(context, centerX, centerY, radius);
            case 12 -> falling(context, centerX, centerY, radius, 0);
            case 13 -> rising(context, centerX, centerY, radius, 0);
            case 14 -> falling(context, centerX, centerY, radius, 1);
            case 15 -> orbits(context, centerX, centerY, radius);
            case 16 -> lightning(context, centerX, centerY, radius);
            case 17 -> rising(context, centerX, centerY, radius, 1);
            case 18 -> rising(context, centerX, centerY, radius, 2);
            case 19 -> flowerCrown(context, centerX, headY - 2, radius);
            case 20 -> swords(context, centerX, centerY, radius);
            case 21 -> butterflies(context, centerX, centerY, radius);
            case 22 -> moon(context, centerX, centerY, radius);
            case 23 -> runeCircle(context, centerX, centerY, radius);
            default -> { }
        }
    }

    private static double seconds() {
        return Util.getMillis() / 1000.0;
    }

    private static void line(GuiGraphicsExtractor context, double x0, double y0, double x1, double y1, int thick, int color) {
        int steps = (int) Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(x0 + (x1 - x0) * i / steps);
            int y = (int) Math.round(y0 + (y1 - y0) * i / steps);
            context.fill(x, y, x + thick, y + thick, color);
        }
    }

    private static void ellipse(GuiGraphicsExtractor context, int cx, int cy, double rx, double ry, double tilt, int thick, int color) {
        int steps = (int) Math.max(24, rx * 4);
        for (int i = 0; i < steps; i++) {
            double a = i * Math.PI * 2 / steps;
            double x = Math.cos(a) * rx;
            double y = Math.sin(a) * ry;
            int px = cx + (int) Math.round(x * Math.cos(tilt) - y * Math.sin(tilt));
            int py = cy + (int) Math.round(x * Math.sin(tilt) + y * Math.cos(tilt));
            context.fill(px, py, px + thick, py + thick, color);
        }
    }

    private static void halo(GuiGraphicsExtractor context, int centerX, int y, int radius) {
        int bob = (int) Math.round(Math.sin(seconds() * 2) * 2);
        double rx = Math.max(8, radius * 0.3);
        ellipse(context, centerX, y + bob, rx + 1, rx / 3 + 1, 0, 1, 0x88FFE9A0);
        ellipse(context, centerX, y + bob, rx, rx / 3, 0, 2, 0xFFFFE27A);
    }

    private static void wings(GuiGraphicsExtractor context, int centerX, int centerY, int radius,
                              int light, int dark, boolean demon) {
        double flap = Math.sin(seconds() * 2.2) * radius * 0.08;
        int thick = Math.max(3, radius / 9);
        for (int side = -1; side <= 1; side += 2) {
            double rootX = centerX + side * radius * 0.2;
            double tipX = centerX + side * radius * 1.05;
            double tipY = centerY - radius * 0.7 - flap;
            for (int i = 0; i < 7; i++) {
                double f = i / 6.0;
                double endX = tipX - side * radius * 0.55 * f;
                double endY = tipY + radius * (0.45 + 0.75 * f) + (demon && i % 2 == 0 ? radius * 0.12 : 0);
                double startX = tipX + (rootX - tipX) * f;
                double startY = tipY + (centerY - radius * 0.2 - tipY) * f;
                line(context, startX, startY, endX, endY, thick, i % 2 == 0 ? light : dark);
            }
            line(context, rootX, centerY - radius * 0.2, tipX, tipY, thick + 1, demon ? dark : light);
        }
    }

    private static void horns(GuiGraphicsExtractor context, int centerX, int headY, int radius) {
        int size = Math.max(9, radius / 4);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < size; i++) {
                int half = Math.max(1, (size - i) / 3);
                int x = centerX + side * (size / 2 + (i * i) / size);
                context.fill(x - half, headY - i, x + half + 1, headY - i + 1, i > size * 2 / 3 ? 0xFFF2E3C9 : 0xFFB3122F);
            }
        }
    }

    private static void catEars(GuiGraphicsExtractor context, int centerX, int headY, int radius) {
        int size = Math.max(8, radius / 5);
        for (int side = -1; side <= 1; side += 2) {
            int x = centerX + side * size;
            for (int i = 0; i < size; i++) {
                int half = (size - i) / 2;
                context.fill(x - half, headY - i, x + half + 1, headY - i + 1, VisualAppearance.accent());
                if (half > 1) context.fill(x - half + 2, headY - i, x + half - 1, headY - i + 1, 0xFFF7B8D0);
            }
        }
    }

    private static void bunnyEars(GuiGraphicsExtractor context, int centerX, int headY, int radius) {
        int size = Math.max(13, radius / 3);
        double sway = Math.sin(seconds() * 1.8) * 1.5;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < size; i++) {
                int half = (int) Math.round(Math.sin(Math.PI * (i + 1) / (size + 1)) * size / 5);
                int x = centerX + side * size / 3 + (int) Math.round((side * 2 + sway) * i / size);
                context.fill(x - half, headY - i, x + half + 1, headY - i + 1, 0xFFF4F0FA);
                if (half > 1 && i < size - 3) context.fill(x - half + 1, headY - i, x + half, headY - i + 1, 0xFFF7A8C8);
            }
        }
    }

    private static void flames(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        double time = seconds();
        for (int i = 0; i < 22; i++) {
            double life = (time * 0.7 + i * 0.137) % 1.0;
            int x = centerX + (int) (((i * 37 % 22) / 21.0 - 0.5) * radius * 1.5 + Math.sin(time * 3 + i) * 2);
            int y = centerY + (int) (radius * 0.9 - life * radius * 1.8);
            int size = 1 + (int) ((1 - life) * Math.max(2, radius / 14));
            int color = life < 0.3 ? 0xFFFFE27A : life < 0.65 ? 0xFFFF8A2A : 0xAAD83A1E;
            diamond(context, x, y, size, color);
        }
    }

    /** kind 0: copos de nieve; 1: pétalos. */
    private static void falling(GuiGraphicsExtractor context, int centerX, int centerY, int radius, int kind) {
        double time = seconds();
        for (int i = 0; i < 16; i++) {
            double life = (time * 0.22 + i * 0.219) % 1.0;
            int x = centerX + (int) (((i * 7 % 16) / 15.0 - 0.5) * radius * 2 + Math.sin(time + i) * radius * 0.12);
            int y = centerY - radius + (int) (life * radius * 2);
            int s = i % 3 == 0 ? 3 : 2;
            if (kind == 0) {
                context.fill(x - s, y, x + s + 1, y + 1, 0xFFE8F6FF);
                context.fill(x, y - s, x + 1, y + s + 1, 0xFFE8F6FF);
                context.fill(x - 1, y - 1, x + 2, y + 2, 0xFFB5E8FF);
            } else {
                context.fill(x, y, x + s + 1, y + 2, 0xFFF7A8C8);
                context.fill(x + 1, y + 2, x + s + 2, y + 3, 0xFFE8709F);
            }
        }
    }

    /** kind 0: corazones; 1: burbujas; 2: notas musicales. */
    private static void rising(GuiGraphicsExtractor context, int centerX, int centerY, int radius, int kind) {
        double time = seconds();
        for (int i = 0; i < 10; i++) {
            double life = (time * 0.25 + i * 0.31) % 1.0;
            int x = centerX + (int) (((i * 3 % 10) / 9.0 - 0.5) * radius * 1.9 + Math.sin(time * 1.5 + i) * 3);
            int y = centerY + (int) (radius * 0.85 - life * radius * 1.7);
            if (kind == 0) {
                int color = i % 2 == 0 ? 0xFFFF5C8A : 0xFFFF9BB8;
                context.fill(x - 3, y - 2, x - 1, y - 1, color);
                context.fill(x + 1, y - 2, x + 3, y - 1, color);
                context.fill(x - 4, y - 1, x + 4, y + 1, color);
                context.fill(x - 3, y + 1, x + 3, y + 2, color);
                context.fill(x - 2, y + 2, x + 2, y + 3, color);
                context.fill(x - 1, y + 3, x + 1, y + 4, color);
            } else if (kind == 1) {
                int r = 2 + i % 3;
                ellipse(context, x, y, r, r, 0, 1, 0xCCA8E6FF);
                context.fill(x - 1, y - 1, x, y, 0xFFFFFFFF);
            } else {
                int color = VisualAppearance.accent();
                context.fill(x + 2, y - 6, x + 3, y + 1, color);
                context.fill(x + 3, y - 6, x + 5, y - 4, color);
                context.fill(x - 1, y - 1, x + 2, y + 2, color);
            }
        }
    }

    private static void orbits(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        double time = seconds();
        for (int i = 0; i < 3; i++) {
            double tilt = i * Math.PI / 3;
            double rx = radius * 0.95;
            double ry = radius * 0.3;
            ellipse(context, centerX, centerY, rx, ry, tilt, 1, 0x66FFFFFF);
            double a = time * (1.1 + i * 0.3) + i * 2;
            double x = Math.cos(a) * rx;
            double y = Math.sin(a) * ry;
            diamond(context, centerX + (int) (x * Math.cos(tilt) - y * Math.sin(tilt)),
                    centerY + (int) (x * Math.sin(tilt) + y * Math.cos(tilt)), 3, VisualAppearance.accent());
        }
    }

    private static void lightning(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        long frame = Util.getMillis() / 110;
        for (int bolt = 0; bolt < 4; bolt++) {
            if ((frame + bolt * 3) % 7 > 3) continue;
            java.util.Random random = new java.util.Random(frame * 31 + bolt);
            double x = centerX + (bolt % 2 == 0 ? -1 : 1) * radius * (0.55 + random.nextDouble() * 0.35);
            double y = centerY - radius * (0.8 - bolt / 2 * 0.7);
            for (int segment = 0; segment < 4; segment++) {
                double nextX = x + (random.nextDouble() - 0.5) * radius * 0.35;
                double nextY = y + radius * 0.18;
                line(context, x, y, nextX, nextY, 2, segment % 2 == 0 ? 0xFFEAF6FF : 0xFF8FD0FF);
                x = nextX;
                y = nextY;
            }
        }
    }

    private static void flowerCrown(GuiGraphicsExtractor context, int centerX, int y, int radius) {
        int half = Math.max(10, radius / 4);
        int[] colors = {0xFFF7A8C8, 0xFFFFE27A, 0xFFB68AE8, 0xFF83C9D6, 0xFFFF7F66};
        for (int i = 0; i < 5; i++) {
            int x = centerX - half + i * half / 2;
            int lift = i == 2 ? 4 : i == 1 || i == 3 ? 3 : 0;
            diamond(context, x - 3, y - lift + 2, 2, 0xFF5F9A57);
            diamond(context, x, y - lift, 3, colors[i]);
            context.fill(x, y - lift, x + 1, y - lift + 1, 0xFFFFFFFF);
        }
    }

    private static void swords(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        int thick = Math.max(2, radius / 24);
        for (int side = -1; side <= 1; side += 2) {
            double tipX = centerX + side * radius * 0.9;
            double tipY = centerY - radius * 0.85;
            double hiltX = centerX - side * radius * 0.55;
            double hiltY = centerY + radius * 0.6;
            line(context, hiltX, hiltY, tipX, tipY, thick, 0xFFD6DEEA);
            double guardX = hiltX + side * radius * 0.2;
            double guardY = hiltY - radius * 0.2;
            line(context, guardX - radius * 0.14, guardY - side * radius * 0.14,
                    guardX + radius * 0.14, guardY + side * radius * 0.14, thick, VisualAppearance.accent());
            diamond(context, (int) hiltX, (int) hiltY, thick + 1, VisualAppearance.accent());
        }
    }

    private static void butterflies(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        double time = seconds();
        for (int i = 0; i < 5; i++) {
            double a = time * 0.45 + i * Math.PI * 2 / 5;
            int x = centerX + (int) (Math.cos(a) * radius * 0.85);
            int y = centerY + (int) (Math.sin(a * 2 + i) * radius * 0.55);
            int open = 2 + (int) Math.round(Math.abs(Math.sin(time * 9 + i)) * 2);
            int color = i % 2 == 0 ? VisualAppearance.accent() : 0xFF83C9D6;
            for (int side = -1; side <= 1; side += 2) {
                diamond(context, x + side * open, y - 1, open > 2 ? 3 : 2, color);
                diamond(context, x + side * (open - 1), y + 2, 1, color);
            }
            context.fill(x, y - 3, x + 1, y + 4, 0xFF2A1A30);
        }
    }

    private static void moon(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        int r = (int) (radius * 0.85);
        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.sqrt(r * r - dy * dy);
            double inner = r * r * 0.8 - dy * dy;
            int cut = inner > 0 ? (int) Math.sqrt(inner) - r * 2 / 5 : -r;
            int from = centerX - outer;
            int to = centerX - Math.max(cut, -outer);
            if (to > from) context.fill(from, centerY + dy, to, centerY + dy + 1, 0xCCF5E6A8);
        }
        for (int i = 0; i < 5; i++) {
            if ((Util.getMillis() / 400 + i) % 4 == 0) continue;
            diamond(context, centerX + (int) (radius * (0.45 + (i % 2) * 0.3)),
                    centerY - radius / 2 + i * radius / 4, i % 2 + 1, 0xFFFFFFFF);
        }
    }

    private static void runeCircle(GuiGraphicsExtractor context, int centerX, int centerY, int radius) {
        double time = seconds();
        int color = VisualAppearance.accent();
        ellipse(context, centerX, centerY, radius * 0.95, radius * 0.95, 0, 1, color);
        ellipse(context, centerX, centerY, radius * 0.75, radius * 0.75, 0, 1, color);
        for (int i = 0; i < 10; i++) {
            double a = -time * 0.35 + i * Math.PI / 5;
            int x = centerX + (int) (Math.cos(a) * radius * 0.85);
            int y = centerY + (int) (Math.sin(a) * radius * 0.85);
            context.fill(x, y - 2, x + 1, y + 3, 0xFFFFFFFF);
            context.fill(x - 1 + i % 3, y - 2 + i % 4, x + 2, y - 1 + i % 4, 0xFFFFFFFF);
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
