package com.aetherium.visual.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashSet;
import java.util.Set;

/**
 * Tema de temporada que envía el servidor. Se muestra por encima de lo que eligió el jugador sin
 * borrarlo: al terminar la temporada o salir del servidor vuelve su elección. Si el jugador cambia
 * una opción durante la temporada, o la apaga entera, manda su decisión.
 */
final class Season {
    static final String THEME = "theme";
    static final String PATTERN = "pattern";
    static final String DECORATION = "decoration";
    static final String BACKGROUND = "background";
    static final String CURSOR = "cursor";
    static final String TRAIL = "trail";
    private static final String ALL = "all";

    private record Active(String id, String name, int theme, int pattern, int decoration, int background,
                          String remoteBackground, int cursor, String remoteCursor, int trail) {}

    private static volatile Active active;
    /** Temporada a la que se refieren "skipped" (se guarda en la configuración). */
    static String skippedSeason = "";
    static final Set<String> skipped = new HashSet<>();

    private Season() {}

    static void apply(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            active = null;
            return;
        }
        JsonObject o = element.getAsJsonObject();
        String id = text(o, "id");
        if (id.isBlank()) {
            active = null;
            return;
        }
        String background = text(o, "fondo");
        String cursor = text(o, "flecha");
        active = new Active(id, text(o, "nombre").isBlank() ? id : text(o, "nombre"),
                index(text(o, "tema"), VisualAppearance.themeCount(), VisualAppearance::themeName),
                index(text(o, "borde"), BorderStyle.count(), BorderStyle::name),
                index(text(o, "adorno"), VisualAppearance.decorationCount(), VisualAppearance::decorationName),
                index(background, VisualAppearance.backgroundCount(), VisualAppearance::backgroundName),
                background.startsWith("fondo:") ? background : "",
                index(cursor, CursorLayer.count(), CursorLayer::name),
                cursor.startsWith("flecha:") ? cursor : "",
                Trail.indexOf(text(o, "estela")));
        if (!id.equals(skippedSeason)) {
            skippedSeason = id;
            skipped.clear();
        }
    }

    static void clear() {
        active = null;
    }

    /** Nombre de la temporada en curso, o "" si no hay. */
    static String name() {
        Active season = active;
        return season == null ? "" : season.name();
    }

    static boolean enabled() {
        return !skipped.contains(ALL);
    }

    /** Apaga o enciende la temporada; al encenderla se olvidan los cambios manuales. */
    static void toggle() {
        boolean enable = !enabled();
        skipped.clear();
        if (!enable) skipped.add(ALL);
        VisualSettings.save();
    }

    /** El jugador eligió algo a mano: esa opción deja de seguir la temporada. */
    static void chosen(String field) {
        if (active != null) skipped.add(field);
    }

    private static Active use(String field) {
        Active season = active;
        return season == null || skipped.contains(ALL) || skipped.contains(field) ? null : season;
    }

    static int theme(int own) {
        Active s = use(THEME);
        return s == null || s.theme() < 0 ? own : s.theme();
    }

    static int pattern(int own) {
        Active s = use(PATTERN);
        return s == null || s.pattern() < 0 ? own : s.pattern();
    }

    static int decoration(int own) {
        Active s = use(DECORATION);
        return s == null || s.decoration() < 0 ? own : s.decoration();
    }

    static int background(int own) {
        Active s = use(BACKGROUND);
        return s == null || s.background() < 0 ? own : s.background();
    }

    /** Fondo del servidor a mostrar; uno de temporada incluido en el mod anula el del jugador. */
    static String remoteBackground(String own) {
        Active s = use(BACKGROUND);
        if (s == null) return own;
        if (RemoteAssets.find(s.remoteBackground()) != null) return s.remoteBackground();
        return s.background() >= 0 ? "" : own;
    }

    static int cursor(int own) {
        Active s = use(CURSOR);
        return s == null || s.cursor() < 0 ? own : s.cursor();
    }

    static String remoteCursor(String own) {
        Active s = use(CURSOR);
        if (s == null) return own;
        if (RemoteAssets.find(s.remoteCursor()) != null) return s.remoteCursor();
        return s.cursor() >= 0 ? "" : own;
    }

    static int trail(int own) {
        Active s = use(TRAIL);
        return s == null || s.trail() < 0 ? own : s.trail();
    }

    private interface Names {
        String at(int index);
    }

    private static int index(String name, int count, Names names) {
        for (int i = 0; i < count; i++) {
            if (names.at(i).equalsIgnoreCase(name)) return i;
        }
        return -1;
    }

    private static String text(JsonObject o, String key) {
        JsonElement value = o.get(key);
        return value == null || !value.isJsonPrimitive() ? "" : value.getAsString();
    }
}
