package com.aetherium.visual.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/**
 * Borde del tema que rodea la interfaz. Cada patrón es un mosaico de píxeles que se repite por los
 * cuatro lados: la primera fila es la exterior. '#' color del tema, '+' claro, '-' oscuro.
 */
final class BorderStyle {
    private record Pattern(String name, boolean corners, int speed, String... rows) {}

    private static final Pattern[] PATTERNS = {
            new Pattern("Lisa", false, 0, "##", "##"),
            new Pattern("Doble", true, 0, "##", "##", "..", "..", "--"),
            new Pattern("Rayas", true, 0, "######....", "######....", "######...."),
            new Pattern("Puntos", true, 0, "......", ".++...", "+##-..", "+##-..", ".--..."),
            new Pattern("Rombos", true, 0, "....#.....", "...###....", "..#+##....", ".#++###.##", "..####-...", "...###....", "....#....."),
            new Pattern("Cadena", true, 0, ".####.......", "#....#......", "#....#######", "#....#......", ".####......."),
            new Pattern("Griega", true, 0, "##########", ".........#", ".######..#", ".#....#..#", ".#..###..#", ".#.......#", ".#########"),
            new Pattern("Ondas", true, 0, "..+++.......", ".+###+......", "+#...#+.....", "#.....#.....", ".......#...#", "........#.#.", ".........#.."),
            new Pattern("Zigzag", true, 0, "#.......", "+#.....#", ".+#...#+", "..+#.#+.", "...+#+..", "....+..."),
            new Pattern("Trenza", true, 0, "##....--", "+##..--+", ".+##--+.", "..+##+..", ".--+##..", "--+..##.", "-+....##"),
            new Pattern("Estrellas", true, 0, "......#.......", ".....+#+......", "...#######....", "-...#+++#...--", ".....###......", "....##.##.....", "....#...#....."),
            new Pattern("Runas", true, 0, "--------------", ".#.#..###..#..", ".##...#.#.###.", ".#....###..#..", ".##...#...#.#.", ".#.#..#...#.#.", "--------------"),
            new Pattern("Escamas", true, 0, "########", "#+....+#", ".#+..+#.", "..####..", "##....##", "+......+"),
            new Pattern("Llamas", true, 0, "##########", "##########", ".###.#.##.", ".##..#.##.", "..#....#..", "..+....+..", "..+......."),
            new Pattern("Enredadera", true, 0, "..++........", ".+##........", ".##.........", "##..##....##", ".....##..##.", "......####..", "........++.."),
            new Pattern("Cristales", true, 0, "-#########-", ".+#-..+#-..", ".+#-..+#-..", ".+#-...+...", ".+#-.......", "..+........"),
            new Pattern("Almenas", true, 0, "########", "########", "####....", "####....", "####...."),
            new Pattern("Corazones", true, 0, "..........", ".##.##....", "#++####...", "#+#####...", ".#####....", "..###.....", "...#......"),
            new Pattern("Marcha mágica", true, 40, "+++++.......", "#####.......", "-----.......", "............", "......##....", "......##...."),
            new Pattern("Brillo en movimiento", true, 18,
                    "########################++++++##########", "########################++++++##########", "........................................", "------------------------++++++----------"),
    };
    private static final int CORNER = 7;

    private BorderStyle() {}

    static int count() {
        return PATTERNS.length;
    }

    static String name(int index) {
        return PATTERNS[clamp(index)].name();
    }

    private static int clamp(int index) {
        return Math.max(0, Math.min(index, PATTERNS.length - 1));
    }

    /** Rodea el rectángulo con el patrón y color elegidos. */
    static void draw(GuiGraphicsExtractor context, int x, int y, int width, int height) {
        Pattern pattern = PATTERNS[clamp(Season.pattern(VisualAppearance.borderPattern))];
        int color = VisualAppearance.accent();
        int margin = pattern.corners() ? CORNER : 0;
        for (int side = 0; side < 4; side++) {
            boolean horizontal = side < 2;
            int length = (horizontal ? width : height) - margin * 2;
            side(context, pattern, color, side, x, y, width, height, margin, length);
        }
        if (pattern.corners()) {
            corner(context, x, y, color);
            corner(context, x + width - CORNER, y, color);
            corner(context, x, y + height - CORNER, color);
            corner(context, x + width - CORNER, y + height - CORNER, color);
        }
    }

    /** Tira de muestra para la Biblioteca Visual. */
    static void preview(GuiGraphicsExtractor context, int index, int x, int y, int length) {
        Pattern pattern = PATTERNS[clamp(index)];
        side(context, pattern, VisualAppearance.accent(), 0, x, y, length, pattern.rows().length, 0, length);
    }

    static int previewHeight(int index) {
        return PATTERNS[clamp(index)].rows().length;
    }

    /** side: 0 arriba, 1 abajo, 2 izquierda, 3 derecha. */
    private static void side(GuiGraphicsExtractor context, Pattern pattern, int color, int side,
                             int x, int y, int width, int height, int margin, int length) {
        String[] rows = pattern.rows();
        int period = rows[0].length();
        int shift = pattern.speed() == 0 ? -((length % period) / 2)
                : (int) ((Util.getMillis() * pattern.speed() / 1000) % period);
        for (int depth = 0; depth < rows.length; depth++) {
            String row = rows[depth];
            int start = 0;
            char current = '.';
            for (int t = 0; t <= length; t++) {
                char next = t == length ? '.' : row.charAt(Math.floorMod(t + shift, period));
                if (next == current) continue;
                if (current != '.') {
                    int from = margin + start;
                    int to = margin + t;
                    int tint = current == '+' ? mix(color, 0xFFFFFF) : current == '-' ? mix(color, 0x000000) : color;
                    switch (side) {
                        case 0 -> context.fill(x + from, y + depth, x + to, y + depth + 1, tint);
                        case 1 -> context.fill(x + from, y + height - depth - 1, x + to, y + height - depth, tint);
                        case 2 -> context.fill(x + depth, y + from, x + depth + 1, y + to, tint);
                        default -> context.fill(x + width - depth - 1, y + from, x + width - depth, y + to, tint);
                    }
                }
                current = next;
                start = t;
            }
        }
    }

    private static void corner(GuiGraphicsExtractor context, int x, int y, int color) {
        for (int row = 0; row < CORNER; row++) {
            int half = 3 - Math.abs(3 - row);
            context.fill(x + 3 - half, y + row, x + 4 + half, y + row + 1, color);
        }
        context.fill(x + 3, y + 2, x + 4, y + 5, mix(color, 0xFFFFFF));
    }

    private static int mix(int color, int target) {
        int r = (((color >> 16) & 255) + ((target >> 16) & 255)) / 2;
        int g = (((color >> 8) & 255) + ((target >> 8) & 255)) / 2;
        int b = ((color & 255) + (target & 255)) / 2;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
