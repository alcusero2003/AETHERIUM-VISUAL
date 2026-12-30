package com.aetherium.visual.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.sdl.SDLMouse;

/**
 * Flecha del ratón personalizada. Se dibuja encima de cualquier pantalla y, mientras está elegida,
 * se oculta el puntero del sistema. Con "Flecha normal" no se toca nada.
 */
final class CursorLayer {
    private enum Motion { BURST, RING, DOUBLE_RING, SPIRAL, RISE, FALL, IMPLODE, SPARKLE, CROSS }

    private enum Shape { STAR, PLUS, HEART, PAW, DIAMOND, DOT, BUBBLE, FEATHER, FLAME, LEAF, CROWN,
        MOON, GHOST, BOLT, SNOW, TRIANGLE, RUNE, CAT }

    /** hotX/hotY es el punto de la imagen (de 64×64) que coincide con el clic. */
    private record Style(String name, int hotX, int hotY, Motion motion, Shape shape, int color) {}

    private static Style s(String name, int hotX, int hotY, Motion motion, Shape shape, int color) {
        return new Style(name, hotX, hotY, motion, shape, 0xFF000000 | color);
    }

    private static final Style[] STYLES = {
            s("Clásica", 12, 2, Motion.RING, Shape.DOT, 0xE8E8F0), s("Sombra", 8, 3, Motion.IMPLODE, Shape.DOT, 0x9B4DFF),
            s("Neón", 10, 3, Motion.DOUBLE_RING, Shape.PLUS, 0x35D6FF), s("Reliquia", 6, 2, Motion.BURST, Shape.DIAMOND, 0xF2D27A),
            s("Amatista", 9, 2, Motion.BURST, Shape.TRIANGLE, 0xB45CFF), s("Estrella dorada", 17, 2, Motion.CROSS, Shape.STAR, 0xFFD75A),
            s("Ala sagrada", 5, 2, Motion.FALL, Shape.FEATHER, 0xFFF3C4), s("Magma", 10, 2, Motion.RISE, Shape.FLAME, 0xFF4A2A),
            s("Orbe oscuro", 9, 2, Motion.SPIRAL, Shape.DOT, 0xC04CFF),

            s("Conejita", 32, 32, Motion.RISE, Shape.HEART, 0xFF9AC4), s("Gatito", 32, 32, Motion.BURST, Shape.CAT, 0xFFC27A),
            s("Patita", 32, 32, Motion.SPIRAL, Shape.PAW, 0xFFB6CE), s("Zanahoria", 32, 32, Motion.FALL, Shape.LEAF, 0x59D64A),
            s("Corona real", 32, 32, Motion.RISE, Shape.CROWN, 0xFFCF3F), s("Sombrero mago", 32, 32, Motion.SPARKLE, Shape.STAR, 0xFFE066),
            s("Zorro de hielo", 32, 32, Motion.RING, Shape.SNOW, 0xBDEBFF), s("Lobo carmesí", 32, 32, Motion.CROSS, Shape.TRIANGLE, 0xE02A3A),
            s("Máscara kitsune", 32, 32, Motion.DOUBLE_RING, Shape.LEAF, 0xFF5A5A),

            s("Halo", 32, 32, Motion.RING, Shape.STAR, 0xFFE27A), s("Alas doradas", 32, 32, Motion.BURST, Shape.FEATHER, 0xFFE8B0),
            s("Pluma astral", 32, 32, Motion.FALL, Shape.FEATHER, 0x6C8CFF), s("Cetro", 32, 32, Motion.SPIRAL, Shape.STAR, 0xD977FF),
            s("Grimorio", 32, 32, Motion.RISE, Shape.RUNE, 0xC9A0FF), s("Astrolabio", 32, 32, Motion.DOUBLE_RING, Shape.DIAMOND, 0x6FB7FF),
            s("Brújula", 32, 32, Motion.CROSS, Shape.DIAMOND, 0xFFD27A), s("Luna", 32, 32, Motion.SPARKLE, Shape.MOON, 0xE7A8FF),
            s("Galaxia", 32, 32, Motion.SPIRAL, Shape.PLUS, 0x7A9BFF),

            s("Sol", 32, 32, Motion.BURST, Shape.PLUS, 0xFFB52E), s("Agujero negro", 32, 32, Motion.IMPLODE, Shape.BUBBLE, 0x7B3CFF),
            s("Fragmento azul", 8, 3, Motion.BURST, Shape.TRIANGLE, 0x3FA9FF), s("Rubí", 10, 6, Motion.FALL, Shape.DIAMOND, 0xD8203C),
            s("Demonio", 32, 32, Motion.RISE, Shape.FLAME, 0xFF3B1F), s("Espíritu", 32, 32, Motion.RISE, Shape.GHOST, 0xB06BFF),
            s("Fantasma celeste", 32, 32, Motion.DOUBLE_RING, Shape.BUBBLE, 0x8FE3FF), s("Fantasmín", 32, 32, Motion.SPIRAL, Shape.GHOST, 0xE6D5FF),
            s("Fuego oscuro", 32, 32, Motion.RISE, Shape.FLAME, 0x8A3CFF),

            s("Tridente", 32, 32, Motion.CROSS, Shape.BOLT, 0xFFD23F), s("Alas azules", 32, 32, Motion.BURST, Shape.FEATHER, 0x3FB6FF),
            s("Ángel", 32, 32, Motion.FALL, Shape.PLUS, 0xFFF0A8), s("Estrella violeta", 32, 32, Motion.RING, Shape.DIAMOND, 0x9A45E8),
            s("Estrella celeste", 32, 32, Motion.SPARKLE, Shape.DIAMOND, 0x4FD8FF), s("Yin yang", 32, 32, Motion.SPIRAL, Shape.BUBBLE, 0xF4F4FF),
            s("Estrella de sangre", 32, 32, Motion.CROSS, Shape.PLUS, 0xC4142A), s("Ojo rojo", 32, 32, Motion.IMPLODE, Shape.TRIANGLE, 0xFF2D3D),
            s("Sello arcano", 32, 32, Motion.DOUBLE_RING, Shape.RUNE, 0x9C7CFF),

            s("Slime rey", 32, 32, Motion.FALL, Shape.BUBBLE, 0x52C8FF), s("Michi rey", 32, 32, Motion.SPARKLE, Shape.CROWN, 0xFFD84D),
            s("Dragón oscuro", 10, 6, Motion.CROSS, Shape.FLAME, 0x8E55E8), s("Dragón blanco", 32, 32, Motion.RING, Shape.TRIANGLE, 0xD8F1FF),
            s("Fénix", 32, 32, Motion.BURST, Shape.FLAME, 0xFF9A1F), s("Emblema alado", 32, 32, Motion.DOUBLE_RING, Shape.STAR, 0xB070FF),
            s("Escarcha", 2, 3, Motion.SPARKLE, Shape.SNOW, 0x9FE6FF), s("Cristal oscuro", 5, 2, Motion.IMPLODE, Shape.DIAMOND, 0xB04CFF),
            s("Lanza dorada", 2, 9, Motion.CROSS, Shape.STAR, 0xFFE08A),
    };

    private record Effect(double x, double y, long start) {}

    private static final List<Effect> EFFECTS = new ArrayList<>();
    private static final long DURATION = 650;
    private static final int[] SIZES = {32, 48, 64};
    private static final String[] SIZE_NAMES = {"Pequeña", "Mediana", "Grande"};
    private static boolean hidden;
    private static long pressedAt;
    /** El sonido se decide al dibujar, para que al elegir una flecha suene la recién elegida. */
    private static long soundPending;

    private CursorLayer() {}

    static int count() {
        return STYLES.length;
    }

    static String name(int index) {
        return index < 0 ? "Flecha normal" : STYLES[Math.min(index, STYLES.length - 1)].name();
    }

    static int sizeCount() {
        return SIZES.length;
    }

    static String sizeName() {
        return SIZE_NAMES[VisualAppearance.cursorSize];
    }

    static Identifier texture(int index) {
        return Identifier.fromNamespaceAndPath("aetherium",
                String.format("textures/gui/cursors/c%02d.png", index));
    }

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            ScreenEvents.afterExtract(screen).register((current, context) -> render(context));
            ScreenEvents.remove(screen).register(current -> {
                restore();
                Trail.reset();
            });
            ScreenMouseEvents.beforeMouseClick(screen).register((current, event) -> click(event.x(), event.y()));
        });
    }

    private static void click(double x, double y) {
        pressedAt = Util.getMillis();
        soundPending = pressedAt;
        EFFECTS.add(new Effect(x, y, pressedAt));
        if (EFFECTS.size() > 8) EFFECTS.remove(0);
    }

    private static void restore() {
        if (hidden) {
            SDLMouse.SDL_ShowCursor();
            hidden = false;
        }
    }

    private static void render(GuiGraphicsExtractor context) {
        int index = Season.cursor(VisualAppearance.cursor);
        if (index >= STYLES.length) index = -1;
        RemoteAssets.Asset remote = RemoteAssets.find(Season.remoteCursor(VisualAppearance.remoteCursor));
        long now = Util.getMillis();
        context.nextStratum();
        // La estela funciona también con la flecha normal del sistema.
        Trail.render(context, Season.trail(VisualAppearance.trail), context.mouseX(), context.mouseY(), now);
        boolean click = soundPending != 0 && now - soundPending < 250;
        soundPending = 0;
        if (index < 0 && remote == null) {
            restore();
            EFFECTS.clear();
            return;
        }
        if (click) Sounds.play(remote != null ? "ui.server" : String.format("cursor.c%02d", index));
        if (SDLMouse.SDL_CursorVisible()) {
            SDLMouse.SDL_HideCursor();
            hidden = true;
        }
        // Una flecha del servidor usa el efecto de la primera, con el color del tema.
        Style style = remote != null
                ? s("", 0, 0, Motion.BURST, Shape.STAR, VisualAppearance.accent() & 0x00FFFFFF) : STYLES[index];
        for (Iterator<Effect> iterator = EFFECTS.iterator(); iterator.hasNext();) {
            Effect effect = iterator.next();
            float progress = (now - effect.start()) / (float) DURATION;
            if (progress >= 1) iterator.remove();
            else draw(context, style, (int) effect.x(), (int) effect.y(), progress);
        }

        // Tamaño fijo en píxeles de pantalla, sea cual sea la escala de la interfaz.
        float scale = SIZES[VisualAppearance.cursorSize]
                / (float) Minecraft.getInstance().getWindow().getGuiScale() / 64.0F;
        float press = Math.max(0, 1 - (now - pressedAt) / 260.0F);
        float wave = (float) Math.sin(press * Math.PI);
        context.pose().pushMatrix();
        context.pose().translate(context.mouseX(), context.mouseY());
        // Cada flecha reacciona distinto al clic: se encoge, salta, gira o tiembla.
        switch (Math.max(0, index) % 5) {
            case 0 -> context.pose().scale(scale * (1 - 0.3F * wave), scale * (1 - 0.3F * wave));
            case 1 -> {
                context.pose().translate(0, -6 * wave);
                context.pose().scale(scale, scale);
            }
            case 2 -> {
                context.pose().rotate(0.45F * wave);
                context.pose().scale(scale, scale);
            }
            case 3 -> context.pose().scale(scale * (1 + 0.35F * wave), scale * (1 + 0.35F * wave));
            default -> {
                context.pose().translate((float) Math.sin(press * 22) * 3 * press, 0);
                context.pose().scale(scale, scale);
            }
        }
        if (remote == null) {
            context.blit(GuiPipeline.TEXTURED, texture(index), -style.hotX(), -style.hotY(),
                    0.0F, 0.0F, 64, 64, 64, 64);
        } else {
            drawRemote(context, remote);
        }
        context.pose().popMatrix();
    }

    /** Imagen del servidor dentro de 64×64, con su punto de clic (fracciones) en el ratón. */
    private static void drawRemote(GuiGraphicsExtractor context, RemoteAssets.Asset asset) {
        float fit = 64.0F / Math.max(asset.width(), asset.height());
        int drawWidth = Math.max(1, Math.round(asset.width() * fit));
        int drawHeight = Math.max(1, Math.round(asset.height() * fit));
        float[] hot = asset.layout() != null && asset.layout().length == 2 ? asset.layout() : new float[2];
        context.blit(GuiPipeline.TEXTURED, asset.texture(), -Math.round(hot[0] * drawWidth),
                -Math.round(hot[1] * drawHeight), 0.0F, 0.0F, drawWidth, drawHeight,
                asset.width(), asset.height(), asset.width(), asset.height());
    }

    private static void draw(GuiGraphicsExtractor context, Style style, int x, int y, float p) {
        int alpha = (int) (255 * (1 - p * p));
        int color = (style.color() & 0x00FFFFFF) | (alpha << 24);
        double reach = 8 + 22 * Math.sqrt(p);
        switch (style.motion()) {
            case BURST -> ring(context, style.shape(), x, y, reach, 7, 0, color);
            case RING -> ring(context, style.shape(), x, y, 4 + 24 * p, 12, p * 2, color);
            case DOUBLE_RING -> {
                ring(context, style.shape(), x, y, 6 + 24 * p, 8, p * 3, color);
                ring(context, style.shape(), x, y, 3 + 11 * p, 5, -p * 4, color);
            }
            case SPIRAL -> {
                for (int i = 0; i < 9; i++) {
                    double angle = i * 0.8 + p * 7;
                    double radius = (4 + i * 2.6) * Math.min(1, p * 2);
                    glyph(context, style.shape(), x + (int) (Math.cos(angle) * radius),
                            y + (int) (Math.sin(angle) * radius), color);
                }
            }
            case RISE, FALL -> {
                int direction = style.motion() == Motion.RISE ? -1 : 1;
                for (int i = 0; i < 6; i++) {
                    glyph(context, style.shape(), x + (i - 3) * 7 + (int) (Math.sin(p * 9 + i) * 3),
                            y + direction * (int) (p * (20 + (i * 13) % 17)), color);
                }
            }
            case IMPLODE -> ring(context, style.shape(), x, y, 30 * (1 - p) + 2, 10, p * 5, color);
            case SPARKLE -> {
                for (int i = 0; i < 10; i++) {
                    if (((int) (p * 14) + i) % 3 == 0) continue;
                    glyph(context, style.shape(), x + (i * 37 % 47) - 23, y + (i * 29 % 41) - 20, color);
                }
            }
            case CROSS -> {
                for (int arm = 0; arm < 4; arm++) {
                    double angle = arm * Math.PI / 2 + Math.PI / 4;
                    for (int i = 1; i <= 3; i++) {
                        double radius = reach * i / 3;
                        glyph(context, style.shape(), x + (int) (Math.cos(angle) * radius),
                                y + (int) (Math.sin(angle) * radius), color);
                    }
                }
            }
        }
    }

    private static void ring(GuiGraphicsExtractor context, Shape shape, int x, int y, double radius,
                             int parts, double turn, int color) {
        for (int i = 0; i < parts; i++) {
            double angle = turn + i * Math.PI * 2 / parts;
            glyph(context, shape, x + (int) Math.round(Math.cos(angle) * radius),
                    y + (int) Math.round(Math.sin(angle) * radius), color);
        }
    }

    private static final String[][] GLYPHS = {
            {"..#..", ".###.", "#####", ".###.", ".#.#."}, {"..#..", "..#..", "#####", "..#..", "..#.."},
            {".#.#.", "#####", "#####", ".###.", "..#.."}, {".#.#.", "#...#", "..#..", ".###.", ".###."},
            {"..#..", ".###.", "#####", ".###.", "..#.."}, {".....", ".##..", ".##..", ".....", "....."},
            {".###.", "#...#", "#...#", "#...#", ".###."}, {"...##", "..###", ".###.", "###..", "#...."},
            {"..#..", ".##..", ".###.", "#####", ".###."}, {"...##", ".####", "####.", "###..", "#...."},
            {".....", "#.#.#", "#####", "#####", "#####"}, {".###.", "##...", "##...", "##...", ".###."},
            {".###.", "#.#.#", "#####", "#####", "#.#.#"}, {"...#.", "..#..", ".###.", "..#..", ".#..."},
            {"#.#.#", ".###.", "#####", ".###.", "#.#.#"}, {"..#..", "..#..", ".###.", ".###.", "#####"},
            {"###..", "#.#..", "###..", ".#.#.", ".#..#"}, {"#...#", "##.##", "#####", "#.#.#", "#####"},
    };

    private static void glyph(GuiGraphicsExtractor context, Shape shape, int x, int y, int color) {
        String[] rows = GLYPHS[shape.ordinal()];
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 5; col++) {
                if (rows[row].charAt(col) == '#') context.fill(x + col - 2, y + row - 2, x + col - 1, y + row - 1, color);
            }
        }
    }
}
