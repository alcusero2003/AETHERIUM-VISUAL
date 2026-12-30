package com.aetherium.visual.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class VisualAppearance {
    public static volatile int theme = 0;
    public static volatile int borderPattern = 0;
    public static volatile int cursor = -1; // -1 = flecha normal
    public static volatile int cursorSize = 1;
    public static volatile int trail = -1; // -1 = sin estela
    public static volatile int sounds = 2; // ver Sounds
    /** ID de una flecha enviada por el servidor; vacío = usar "cursor". */
    public static volatile String remoteCursor = "";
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

    /** El orden de los cinco primeros se conserva para no cambiar lo que ya guardó cada jugador. */
    private static final String[] THEME_NAMES = {
            "Imperial", "Celestial", "Arcano", "Naturaleza", "Infernal",
            "Rubí", "Zafiro", "Esmeralda", "Amatista", "Sakura", "Turquesa", "Ámbar", "Plata",
            "Hielo", "Lava", "Sombra", "Carmesí", "Océano", "Lima", "Coral", "Arcoíris"
    };
    private static final int[] THEME_COLORS = {
            0xFFE0C27A, 0xFF83C9D6, 0xFFB68AE8, 0xFF91B99A, 0xFFD58A75,
            0xFFE5425C, 0xFF4C7DF0, 0xFF2FCB80, 0xFFA24BE0, 0xFFF29AC2, 0xFF2FD6CF, 0xFFF5A623, 0xFFC9D1DC,
            0xFFB5E8FF, 0xFFFF6A1F, 0xFF7C6A9E, 0xFFB3122F, 0xFF2390B8, 0xFFB4E037, 0xFFFF7F66, 0
    };
    private static final String[] DECORATION_NAMES = {
            "Ornamento astral", "Corona", "Constelación", "Laurel", "Sin decoración",
            "Halo sagrado", "Alas de ángel", "Alas de demonio", "Cuernos", "Orejas de gato",
            "Orejas de conejo", "Aura de fuego", "Copos de nieve", "Corazones", "Pétalos de sakura",
            "Órbitas", "Rayos", "Burbujas", "Notas musicales", "Corona de flores",
            "Espadas cruzadas", "Mariposas", "Luna creciente", "Círculo rúnico"
    };

    public static int accent() {
        return themeColor(Season.theme(theme));
    }

    public static int themeColor(int index) {
        int safe = Math.max(0, Math.min(index, THEME_COLORS.length - 1));
        if (THEME_COLORS[safe] != 0) return THEME_COLORS[safe];
        // Arcoíris: recorre el círculo de color cada seis segundos.
        float hue = (net.minecraft.util.Util.getMillis() % 6000) / 6000.0F;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.55F, 1.0F);
    }

    public static int themeCount() {
        return THEME_NAMES.length;
    }

    public static String themeName(int index) {
        return THEME_NAMES[Math.max(0, Math.min(index, THEME_NAMES.length - 1))];
    }

    public static String themeName() {
        return themeName(Season.theme(theme));
    }

    public static int decorationCount() {
        return DECORATION_NAMES.length;
    }

    public static String decorationName(int index) {
        return DECORATION_NAMES[Math.max(0, Math.min(index, DECORATION_NAMES.length - 1))];
    }

    public static String frameName() {
        return frame < 0 ? "Sin marco" : String.format("Marco %02d", Math.min(frame + 1, FRAME_HEIGHTS.length));
    }

    public static String decorationName() {
        return decorationName(Season.decoration(portraitDecoration));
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

    public static Identifier frameTexture() {
        return frameTexture(frame);
    }

    public static Identifier frameTexture(int index) {
        int safe = Math.max(0, Math.min(index, FRAME_HEIGHTS.length - 1)) + 1;
        return Identifier.fromNamespaceAndPath("aetherium", "textures/gui/frames/frame" + safe + ".png");
    }

    public static int frameTextureHeight(int index) {
        return FRAME_HEIGHTS[Math.max(0, Math.min(index, FRAME_HEIGHTS.length - 1))];
    }

    public static Identifier backgroundTexture() {
        return backgroundTexture(Season.background(background));
    }

    public static Identifier backgroundTexture(int index) {
        String id = BACKGROUND_IDS[Math.max(0, Math.min(index, BACKGROUND_IDS.length - 1))];
        return Identifier.fromNamespaceAndPath("aetherium", "textures/gui/characters/" + id + ".png");
    }

    public static Identifier backgroundThumbnail(int index) {
        String id = BACKGROUND_IDS[Math.max(0, Math.min(index, BACKGROUND_IDS.length - 1))];
        return Identifier.fromNamespaceAndPath("aetherium", "textures/gui/thumbs/" + id + ".png");
    }

    public static int backgroundTextureWidth() {
        return BACKGROUND_WIDTHS[Math.max(0, Math.min(Season.background(background), BACKGROUND_WIDTHS.length - 1))];
    }

    /** Ilustración propia de un menú (1280×720), a pantalla completa y sin deformarse. */
    static void drawArt(GuiGraphicsExtractor context, String name, int width, int height) {
        Identifier texture = Identifier.fromNamespaceAndPath("aetherium", "textures/gui/art/" + name + ".png");
        float scale = Math.max(width / 1280.0F, height / 720.0F);
        int regionWidth = Math.min(1280, Math.round(width / scale));
        int regionHeight = Math.min(720, Math.round(height / scale));
        context.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, texture, 0, 0,
                (1280 - regionWidth) / 2.0F, (720 - regionHeight) / 2.0F,
                width, height, regionWidth, regionHeight, 1280, 720);
    }

    static int backgroundWidth(int index) {
        return BACKGROUND_WIDTHS[Math.max(0, Math.min(index, BACKGROUND_WIDTHS.length - 1))];
    }

    /** Llena la pantalla con una imagen, recortando lo que sobra sin deformarla. */
    static void drawCover(GuiGraphicsExtractor context, Identifier texture, int textureWidth, int textureHeight,
                          int width, int height) {
        float scale = Math.max(width / (float) textureWidth, height / (float) textureHeight);
        int regionWidth = Math.min(textureWidth, Math.round(width / scale));
        int regionHeight = Math.min(textureHeight, Math.round(height / scale));
        context.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, texture, 0, 0,
                (textureWidth - regionWidth) / 2.0F, (textureHeight - regionHeight) / 2.0F,
                width, height, regionWidth, regionHeight, textureWidth, textureHeight);
    }

    static void drawCover(GuiGraphicsExtractor context, RemoteAssets.Asset image, int width, int height) {
        float scale = Math.max(width / (float) image.width(), height / (float) image.height());
        int regionWidth = Math.min(image.width(), Math.round(width / scale));
        int regionHeight = Math.min(image.height(), Math.round(height / scale));
        RemoteAssets.draw(context, image, 0, 0, width, height, (image.width() - regionWidth) / 2.0F,
                (image.height() - regionHeight) / 2.0F, regionWidth, regionHeight);
    }

    /** Dibuja el fondo elegido llenando toda la pantalla, recortado sin deformarse. */
    public static void drawBackground(GuiGraphicsExtractor context, int width, int height) {
        RemoteAssets.Asset remote = RemoteAssets.find(Season.remoteBackground(remoteBackground));
        if (remote != null) {
            drawCover(context, remote, width, height);
            return;
        }
        Identifier texture = backgroundTexture();
        int textureWidth = backgroundTextureWidth();
        int textureHeight = 540;
        float scale = Math.max(width / (float) textureWidth, height / (float) textureHeight);
        int regionWidth = Math.min(textureWidth, Math.round(width / scale));
        int regionHeight = Math.min(textureHeight, Math.round(height / scale));
        context.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, texture, 0, 0,
                (textureWidth - regionWidth) / 2.0F, (textureHeight - regionHeight) / 2.0F,
                width, height, regionWidth, regionHeight, textureWidth, textureHeight);
    }
}
