package com.aetherium.visual.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class VisualAppearance {
    public static volatile int theme = 0;
    public static volatile int frame = -1; // -1 = sin marco
    public static volatile int portraitDecoration = 0;
    public static volatile int background = 0;
    /** ID de una imagen del servidor; vacío = usar la incluida en el mod. */
    public static volatile String remoteFrame = "";
    public static volatile String remoteBackground = "";

    private static final String[] BACKGROUND_IDS = {
            "aventureros", "bienvenida", "conejita_baculo", "conejita_maga",
            "diosa_celestial", "diosa_reino", "gatos_corona", "gif_aventura",
            "gif_cerezos", "gif_gatos", "gif_hechizo", "gif_luna",
            "gif_sakura", "portal_dioses", "portal_dioses2",
            "castillo_nubes", "cazadora_dragon", "celestial_girl", "conejita_lunar",
            "ciudad_celeste", "diosa_solar", "dioses_olvidados",
            "kitsune_sakura", "kraken", "logo_aetherium", "navidad_campamento", "navidad_travesura", "portal_vacio", "reinas_medievales", "succubus_demon", "reino_elfico", "senor_vacio"
    };
    private static final String[] BACKGROUND_NAMES = {
            "Aventureros", "Bienvenida", "Conejita · Báculo", "Conejita · Maga",
            "Diosa Celestial", "Diosa del Reino", "Gatos y Corona", "Aventura",
            "Cerezos", "Gatos", "Hechizo", "Luna", "Sakura",
            "Portal de Dioses", "Portal de Dioses II",
            "Castillo en las Nubes", "Cazadora y Dragón", "Chica Celestial", "Conejita Lunar",
            "Ciudad Celeste", "Diosa Solar", "Dioses Olvidados",
            "Kitsune Sakura", "Kraken", "Logo AETHERIUM", "Navidad · Campamento", "Navidad · Travesura", "Portal del Vacío", "Reinas Medievales", "Súcubo", "Reino Élfico", "Señor del Vacío"
    };
    private static final int[] BACKGROUND_WIDTHS = {
            960, 960, 960, 960, 960, 960, 960, 821, 821, 821, 821, 821, 821, 960, 960,
            960, 960, 960, 960, 960, 960, 960,
            960, 960, 960, 960, 960, 960, 960, 960, 960, 960
    };
    private static final int[] FRAME_HEIGHTS = {
            600, 612, 593, 595, 603, 599, 602, 591, 607, 594, 600, 635, 360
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
        return frame < 0 ? "Sin marco" : String.format("Marco %02d", Math.min(frame + 1, FRAME_HEIGHTS.length));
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

    public static int frameCount() {
        return FRAME_HEIGHTS.length;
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

    public static ResourceLocation frameTexture() {
        return frameTexture(frame);
    }

    public static ResourceLocation frameTexture(int index) {
        int safe = Math.max(0, Math.min(index, FRAME_HEIGHTS.length - 1)) + 1;
        return ResourceLocation.fromNamespaceAndPath("aetherium", "textures/gui/frames/frame" + safe + ".png");
    }

    public static int frameTextureHeight(int index) {
        return FRAME_HEIGHTS[Math.max(0, Math.min(index, FRAME_HEIGHTS.length - 1))];
    }

    public static ResourceLocation backgroundTexture() {
        return backgroundTexture(background);
    }

    public static ResourceLocation backgroundTexture(int index) {
        String id = BACKGROUND_IDS[Math.max(0, Math.min(index, BACKGROUND_IDS.length - 1))];
        return ResourceLocation.fromNamespaceAndPath("aetherium", "textures/gui/characters/" + id + ".png");
    }

    public static ResourceLocation backgroundThumbnail(int index) {
        String id = BACKGROUND_IDS[Math.max(0, Math.min(index, BACKGROUND_IDS.length - 1))];
        return ResourceLocation.fromNamespaceAndPath("aetherium", "textures/gui/thumbs/" + id + ".png");
    }

    public static int backgroundTextureWidth() {
        return BACKGROUND_WIDTHS[Math.max(0, Math.min(background, BACKGROUND_WIDTHS.length - 1))];
    }

    /** Dibuja el fondo elegido llenando toda la pantalla, recortado sin deformarse. */
    public static void drawBackground(GuiGraphics context, int width, int height) {
        RemoteAssets.Asset remote = RemoteAssets.find(remoteBackground);
        ResourceLocation texture = remote != null ? remote.texture() : backgroundTexture();
        int textureWidth = remote != null ? remote.width() : backgroundTextureWidth();
        int textureHeight = remote != null ? remote.height() : 540;
        float scale = Math.max(width / (float) textureWidth, height / (float) textureHeight);
        int regionWidth = Math.min(textureWidth, Math.round(width / scale));
        int regionHeight = Math.min(textureHeight, Math.round(height / scale));
        context.blit(RenderType::guiTextured, texture, 0, 0,
                (textureWidth - regionWidth) / 2.0F, (textureHeight - regionHeight) / 2.0F,
                width, height, regionWidth, regionHeight, textureWidth, textureHeight);
    }
}
