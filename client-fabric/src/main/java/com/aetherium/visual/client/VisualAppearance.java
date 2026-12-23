package com.aetherium.visual.client;

public final class VisualAppearance {
    public static volatile int theme = 0;
    public static volatile int frame = 0;
    public static volatile int portraitDecoration = 0;
    public static volatile int background = 0;

    private VisualAppearance() {}

    public static int accent() {
        return switch (theme) {
            case 1 -> 0xFF83C9D6; // Celestial
            case 2 -> 0xFFB68AE8; // Arcane
            case 3 -> 0xFF91B99A; // Nature
            case 4 -> 0xFFD58A75; // Infernal
            default -> 0xFFE0C27A; // Royal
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
        return switch (frame) {
            case 1 -> "Plata";
            case 2 -> "Cristal";
            case 3 -> "Runas";
            default -> "Dorado";
        };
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
}
