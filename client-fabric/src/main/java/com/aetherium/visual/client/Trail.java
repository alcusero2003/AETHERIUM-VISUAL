package com.aetherium.visual.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Estela que sigue a la flecha mientras se mueve. Solo se ve en las pantallas, donde hay flecha. */
final class Trail {
    /** rise: píxeles que sube (negativo: cae) durante la vida de la partícula. sway: balanceo lateral. */
    private record Style(String name, int rise, int sway, long life, String[][] glyphs, int... colors) {}

    private static final String[] DOT = {".....", "..#..", ".###.", "..#..", "....."};
    private static final String[] PLUS = {"..#..", "..#..", "#####", "..#..", "..#.."};
    private static final String[] STAR = {"..#..", ".###.", "#####", ".###.", ".#.#."};
    private static final String[] HEART = {".#.#.", "#####", "#####", ".###.", "..#.."};
    private static final String[] FLAME = {"..#..", ".##..", ".###.", "#####", ".###."};
    private static final String[] SNOW = {"#.#.#", ".###.", "#####", ".###.", "#.#.#"};
    private static final String[] PETAL = {"...##", ".####", "####.", "###..", "#...."};
    private static final String[] BUBBLE = {".###.", "#...#", "#...#", "#...#", ".###."};
    private static final String[] BAT = {".....", "#...#", "##.##", "#####", ".#.#."};

    private static final Style[] STYLES = {
            new Style("Brillitos", 4, 0, 550, new String[][]{DOT, PLUS, STAR}, 0xFFE27A, 0xFFFFFF, 0x9FE6FF),
            new Style("Corazones", 18, 4, 800, new String[][]{HEART}, 0xFF5C93, 0xFF9AC4, 0xFF3355),
            new Style("Fuego", 16, 2, 500, new String[][]{FLAME, DOT}, 0xFFD23F, 0xFF8A1F, 0xFF3B1F),
            new Style("Nieve", -18, 5, 900, new String[][]{SNOW, DOT}, 0xFFFFFF, 0xBDEBFF, 0xDDEEFF),
            new Style("Pétalos", -14, 7, 900, new String[][]{PETAL}, 0xFFB6CE, 0xFF8FBC, 0xFFD9E6),
            new Style("Burbujas", 22, 4, 850, new String[][]{BUBBLE, DOT}, 0x8FE3FF, 0x52C8FF, 0xE6F7FF),
            new Style("Estrellas", 0, 0, 650, new String[][]{STAR}, 0xFFD75A, 0xB070FF, 0x6FB7FF),
            new Style("Murciélagos", 10, 8, 800, new String[][]{BAT}, 0x9B4DFF, 0xFF7A1A, 0x5B2A86),
    };

    private record Particle(int x, int y, long start, int glyph, int color, double phase) {}

    private static final List<Particle> PARTICLES = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static final int MAX = 60;
    private static final double SPACING = 7;
    private static int lastX = Integer.MIN_VALUE;
    private static int lastY;
    private static double travelled;

    private Trail() {}

    static int count() {
        return STYLES.length;
    }

    static String name(int index) {
        return index < 0 || index >= STYLES.length ? "Ninguna" : STYLES[index].name();
    }

    static int indexOf(String name) {
        for (int i = 0; i < STYLES.length; i++) {
            if (STYLES[i].name().equalsIgnoreCase(name)) return i;
        }
        return -1;
    }

    static void reset() {
        PARTICLES.clear();
        lastX = Integer.MIN_VALUE;
        travelled = 0;
    }

    static void render(GuiGraphicsExtractor context, int index, int x, int y, long now) {
        if (index < 0 || index >= STYLES.length) {
            reset();
            return;
        }
        Style style = STYLES[index];
        if (lastX != Integer.MIN_VALUE) {
            // Una partícula cada SPACING píxeles recorridos: igual a cualquier velocidad de fotogramas.
            double distance = Math.hypot(x - lastX, y - lastY);
            travelled += distance;
            while (travelled >= SPACING && distance > 0) {
                travelled -= SPACING;
                double back = Math.min(1, travelled / distance);
                PARTICLES.add(new Particle(
                        (int) (x - (x - lastX) * back) + RANDOM.nextInt(7) - 3,
                        (int) (y - (y - lastY) * back) + RANDOM.nextInt(7) - 3,
                        now, RANDOM.nextInt(style.glyphs().length),
                        style.colors()[RANDOM.nextInt(style.colors().length)], RANDOM.nextDouble() * 6.28));
                if (PARTICLES.size() > MAX) PARTICLES.remove(0);
            }
        }
        lastX = x;
        lastY = y;
        for (Iterator<Particle> iterator = PARTICLES.iterator(); iterator.hasNext();) {
            Particle particle = iterator.next();
            float age = (now - particle.start()) / (float) style.life();
            if (age >= 1) {
                iterator.remove();
                continue;
            }
            int alpha = (int) (255 * (1 - age * age));
            if (alpha < 8) continue;
            int color = particle.color() | (alpha << 24);
            int px = particle.x() + (int) Math.round(Math.sin(particle.phase() + age * 8) * style.sway() * age);
            int py = particle.y() - Math.round(style.rise() * age);
            String[] rows = style.glyphs()[particle.glyph() % style.glyphs().length];
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 5; col++) {
                    if (rows[row].charAt(col) == '#') {
                        context.fill(px + col - 2, py + row - 2, px + col - 1, py + row - 1, color);
                    }
                }
            }
        }
    }
}
