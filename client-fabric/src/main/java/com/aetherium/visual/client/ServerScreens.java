package com.aetherium.visual.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Interfaces definidas en el servidor (interfaces.yml). Solo son datos: imágenes, textos y botones. */
final class ServerScreens {
    /** x, y, width y height son porcentajes de la pantalla. */
    record Element(String type, float x, float y, float width, float height, String text, String image,
                   String action, String open, int color) {}

    record Definition(String id, String title, String background, boolean menu, String icon,
                      String description, List<Element> elements) {}

    private static volatile Map<String, Definition> screens = Map.of();

    private ServerScreens() {}

    static void apply(JsonElement element) {
        Map<String, Definition> next = new LinkedHashMap<>();
        if (element != null && element.isJsonObject()) {
            for (var entry : element.getAsJsonObject().entrySet()) {
                if (next.size() >= 16) break;
                JsonObject o = entry.getValue().getAsJsonObject();
                List<Element> elements = new ArrayList<>();
                if (o.has("elementos")) {
                    for (JsonElement item : o.getAsJsonArray("elementos")) {
                        if (elements.size() >= 40) break;
                        JsonObject e = item.getAsJsonObject();
                        elements.add(new Element(text(e, "tipo"), percent(e, "x"), percent(e, "y"),
                                percent(e, "ancho"), percent(e, "alto"), text(e, "texto"), text(e, "imagen"),
                                text(e, "accion"), text(e, "abrir"), color(text(e, "color"))));
                    }
                }
                next.put(entry.getKey(), new Definition(entry.getKey(), text(o, "titulo"), text(o, "fondo"),
                        o.has("menu") && o.get("menu").getAsBoolean(), text(o, "icono"),
                        text(o, "descripcion"), List.copyOf(elements)));
            }
        }
        screens = next;
    }

    static void clear() {
        screens = Map.of();
    }

    static Definition get(String id) {
        return screens.get(id);
    }

    static List<Definition> inMenu() {
        return screens.values().stream().filter(Definition::menu).toList();
    }

    private static String text(JsonObject o, String key) {
        JsonElement value = o.get(key);
        return value == null || !value.isJsonPrimitive() ? "" : value.getAsString();
    }

    private static float percent(JsonObject o, String key) {
        JsonElement value = o.get(key);
        return value == null ? 0 : Math.max(0, Math.min(100, value.getAsFloat()));
    }

    /** "#RRGGBB"; 0 = usar el color predeterminado. */
    private static int color(String value) {
        return value.matches("#[0-9a-fA-F]{6}") ? 0xFF000000 | Integer.parseInt(value.substring(1), 16) : 0;
    }
}
