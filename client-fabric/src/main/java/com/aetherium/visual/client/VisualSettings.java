package com.aetherium.visual.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Guarda la elección de la Biblioteca Visual en config/aetherium_visuals.properties. */
public final class VisualSettings {
    private VisualSettings() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("aetherium_visuals.properties");
    }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file())) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("[AETHERIUM Visual] No se pudo leer la configuración: " + exception.getMessage());
            return;
        }
        VisualAppearance.theme = read(properties, "theme", 0, 0, VisualAppearance.themeCount() - 1);
        VisualAppearance.borderPattern = read(properties, "pattern", 0, 0, BorderStyle.count() - 1);
        VisualAppearance.cursor = read(properties, "cursor", -1, -1, CursorLayer.count() - 1);
        VisualAppearance.cursorSize = read(properties, "cursorSize", 1, 0, CursorLayer.sizeCount() - 1);
        VisualAppearance.trail = read(properties, "trail", -1, -1, Trail.count() - 1);
        VisualAppearance.sounds = read(properties, "sounds", 2, 0, Sounds.count() - 1);
        VisualAppearance.remoteCursor = properties.getProperty("remoteCursor", "");
        Season.skippedSeason = properties.getProperty("season", "");
        Season.skipped.clear();
        for (String field : properties.getProperty("seasonSkip", "").split(",")) {
            if (!field.isBlank()) Season.skipped.add(field);
        }
        VisualAppearance.frame = read(properties, "frame", -1, -1, VisualAppearance.frameCount() - 1);
        VisualAppearance.portraitDecoration = read(properties, "decoration", 0, 0, VisualAppearance.decorationCount() - 1);
        VisualAppearance.background = read(properties, "background", 0, 0, VisualAppearance.backgroundCount() - 1);
        VisualAppearance.remoteFrame = properties.getProperty("remoteFrame", "");
        VisualAppearance.remoteBackground = properties.getProperty("remoteBackground", "");
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("theme", Integer.toString(VisualAppearance.theme));
        properties.setProperty("pattern", Integer.toString(VisualAppearance.borderPattern));
        properties.setProperty("cursor", Integer.toString(VisualAppearance.cursor));
        properties.setProperty("cursorSize", Integer.toString(VisualAppearance.cursorSize));
        properties.setProperty("trail", Integer.toString(VisualAppearance.trail));
        properties.setProperty("sounds", Integer.toString(VisualAppearance.sounds));
        properties.setProperty("remoteCursor", VisualAppearance.remoteCursor);
        properties.setProperty("season", Season.skippedSeason);
        properties.setProperty("seasonSkip", String.join(",", Season.skipped));
        properties.setProperty("frame", Integer.toString(VisualAppearance.frame));
        properties.setProperty("decoration", Integer.toString(VisualAppearance.portraitDecoration));
        properties.setProperty("background", Integer.toString(VisualAppearance.background));
        properties.setProperty("remoteFrame", VisualAppearance.remoteFrame);
        properties.setProperty("remoteBackground", VisualAppearance.remoteBackground);
        try (Writer writer = Files.newBufferedWriter(file())) {
            properties.store(writer, "AETHERIUM Visual");
        } catch (IOException exception) {
            System.err.println("[AETHERIUM Visual] No se pudo guardar la configuración: " + exception.getMessage());
        }
    }

    /** Un valor ausente, no numérico o fuera de rango vuelve al predeterminado. */
    private static int read(Properties properties, String key, int fallback, int min, int max) {
        try {
            int value = Integer.parseInt(properties.getProperty(key, "").trim());
            return value >= min && value <= max ? value : fallback;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
