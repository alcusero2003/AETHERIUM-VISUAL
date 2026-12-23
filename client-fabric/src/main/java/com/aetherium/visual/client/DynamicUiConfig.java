package com.aetherium.visual.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DynamicUiConfig {
    private static volatile List<MenuButton> mainMenu = List.of();
    private static volatile long revision = 0L;
    private static volatile String status = "Sin configuración dinámica";
    private static volatile String assetStatus = "Sin imágenes dinámicas";
    private static volatile String backgroundAsset = "";

    private DynamicUiConfig() {}

    public static void apply(String json) {
        try {
            if (json == null || json.length() > 30000) throw new IllegalArgumentException("Manifiesto demasiado grande");
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("schema") || !"aetherium:client_manifest".equals(root.get("schema").getAsString()))
                throw new IllegalArgumentException("Esquema no compatible");
            if (!root.has("schemaVersion") || root.get("schemaVersion").getAsInt() != 1)
                throw new IllegalArgumentException("Versión de manifiesto no compatible");

            long nextRevision = root.has("revision") ? root.get("revision").getAsLong() : 0L;
            JsonObject ui = root.has("ui") && root.get("ui").isJsonObject() ? root.getAsJsonObject("ui") : null;
            String nextBackground = ui != null && ui.has("background") && ui.get("background").isJsonPrimitive()
                    ? ui.get("background").getAsString() : "";
            JsonArray assets = root.has("assets") && root.get("assets").isJsonArray()
                    ? root.getAsJsonArray("assets") : new JsonArray();
            DynamicAssetManager.sync(assets);

            JsonArray menus = ui == null ? null : ui.getAsJsonArray("menus");
            List<MenuButton> parsed = new ArrayList<>();
            if (menus != null) {
                for (JsonElement menuElement : menus) {
                    JsonObject menu = menuElement.getAsJsonObject();
                    if (!menu.has("id") || !"player.main".equals(menu.get("id").getAsString())) continue;
                    JsonArray components = menu.getAsJsonArray("components");
                    if (components == null) continue;
                    for (JsonElement componentElement : components) {
                        JsonObject component = componentElement.getAsJsonObject();
                        if (!component.has("type") || !"button".equals(component.get("type").getAsString())) continue;
                        boolean visible = !component.has("visible") || component.get("visible").getAsBoolean();
                        if (!visible) continue;
                        String id = component.has("id") ? component.get("id").getAsString() : "button.unknown";
                        String label = component.has("label") ? component.get("label").getAsString() : id;
                        int order = component.has("order") ? component.get("order").getAsInt() : 100;
                        String iconAsset = component.has("icon") && component.get("icon").isJsonPrimitive()
                                ? component.get("icon").getAsString() : "";
                        String actionType = "none";
                        String target = "";
                        if (component.has("action") && component.get("action").isJsonObject()) {
                            JsonObject action = component.getAsJsonObject("action");
                            actionType = action.has("type") ? action.get("type").getAsString() : "none";
                            target = action.has("target") ? action.get("target").getAsString() : "";
                        }
                        parsed.add(new MenuButton(id, label, order, actionType, target, iconAsset));
                    }
                    break;
                }
            }
            parsed.sort(Comparator.comparingInt(MenuButton::order).thenComparing(MenuButton::id));
            mainMenu = List.copyOf(parsed);
            backgroundAsset = nextBackground;
            revision = nextRevision;
            status = "Configuración recibida · revisión " + nextRevision;
        } catch (Exception exception) {
            status = "Manifiesto rechazado: " + exception.getMessage();
        }
    }

    public static List<MenuButton> mainMenu() { return mainMenu; }
    public static long revision() { return revision; }
    public static String status() { return status; }
    public static String assetStatus() { return assetStatus; }
    public static String backgroundAsset() { return backgroundAsset; }
    public static void setAssetStatus(String value) { assetStatus = value == null ? "" : value; }

    public record MenuButton(String id, String label, int order, String actionType, String target, String iconAsset) {}
}
