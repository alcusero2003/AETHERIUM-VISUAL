package com.aetherium.visual.client;

import net.minecraft.util.Identifier;

public final class VisualAppearance {
    public static volatile int theme = 0;
    public static volatile int frame = 0;
    public static volatile int portraitDecoration = 0;
    public static volatile int background = 0;

    private static final String[] BACKGROUND_IDS = {
            "aventureros", "bienvenida", "conejita_baculo", "conejita_maga",
            "diosa_celestial", "diosa_reino", "gatos_corona", "gif_aventura",
            "gif_cerezos", "gif_gatos", "gif_hechizo", "gif_luna",
            "gif_sakura", "portal_dioses", "portal_dioses2"
    };
    private static final String[] BACKGROUND_NAMES = {
            "Aventureros", "Bienvenida", "Conejita · Báculo", "Conejita · Maga",
            "Diosa Celestial", "Diosa del Reino", "Gatos y Corona", "Aventura",
            "Cerezos", "Gatos", "Hechizo", "Luna", "Sakura",
            "Portal de Dioses", "Portal de Dioses II"
    };
    private static final int[] BACKGROUND_WIDTHS = {
            960, 960, 960, 960, 960, 960, 960, 821, 821, 821, 821, 821, 821, 960, 960
    };
    private static final int[] FRAME_HEIGHTS = {
            600, 612, 593, 595, 603, 599, 602, 591, 607, 594, 600, 635
    };

    private VisualAppearance() {}

    public static int accent() {
        return switch (theme) {
            case 1 -> 0xFF83C9D6;
            case 2 -> 0xFFB68AE8;
            case 3 -> 0xFF91B99A;
            case 4 -> 0xFFD58A75;
            default -> 0xFFE0C27A;
        };
    }

    public static String themeName() {
        return switch (theme) {
            case 1 -> "Celestial";
            case 2 -> "Arcano";
            case 3 -> "Naturaleza";
            case 4 -> "Infernal";
            default -> "Imperial";
        };
    }

    public static String frameName() {
        return String.format("Marco %02d", Math.max(1, Math.min(frame + 1, 12)));
    }

    public static String decorationName() {
        return switch (portraitDecoration) {
            case 1 -> "Corona";
            case 2 -> "Constelación";
            case 3 -> "Laurel";
            case 4 -> "Sin decoración";
            default -> "Ornamento astral";
        };
    }

    public static int backgroundCount() {
        return BACKGROUND_IDS.length;
    }

    public static String backgroundName(int index) {
        return BACKGROUND_NAMES[Math.max(0, Math.min(index, BACKGROUND_NAMES.length - 1))];
    }

    public static String[] backgroundNames() {
        return BACKGROUND_NAMES.clone();
    }

    public static Identifier frameTexture() {
        return frameTexture(frame);
    }

    public static Identifier frameTexture(int index) {
        int safe = Math.max(0, Math.min(index, 11)) + 1;
        return Identifier.of("aetherium", "textures/gui/frames/frame" + safe + ".png");
    }

    public static int frameTextureHeight(int index) {
        return FRAME_HEIGHTS[Math.max(0, Math.min(index, FRAME_HEIGHTS.length - 1))];
    }

    public static Identifier backgroundTexture() {
        return backgroundTexture(background);
    }

    public static Identifier backgroundTexture(int index) {
        String id = BACKGROUND_IDS[Math.max(0, Math.min(index, BACKGROUND_IDS.length - 1))];
        return Identifier.of("aetherium", "textures/gui/characters/" + id + ".jpg");
    }

    public static Identifier backgroundThumbnail(int index) {
        String id = BACKGROUND_IDS[Math.max(0, Math.min(index, BACKGROUND_IDS.length - 1))];
        return Identifier.of("aetherium", "textures/gui/thumbs/" + id + ".jpg");
    }

    public static int backgroundTextureWidth() {
        return BACKGROUND_WIDTHS[Math.max(0, Math.min(background, BACKGROUND_WIDTHS.length - 1))];
    }
}
