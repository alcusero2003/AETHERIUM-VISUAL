package com.aetherium.visual.client;

import com.aetherium.visual.client.network.PlayerProfilePayload;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DynamicUiConfig {
    private static volatile List<MenuButton> mainMenu = List.of();
    private static volatile long revision = 0L;
    private static volatile Map<String, List<String>> rankBenefits = Map.of();
    private static volatile String playerRank = "";
    private static volatile Map<String, List<SectionButton>> sections = Map.of();
    private static volatile PlayerProfilePayload profile;
    private static volatile String status = "Sin configuración dinámica";

    private DynamicUiConfig() {}

    public static void apply(String json) {
        try {
            if (json == null || json.length() > 30000) throw new IllegalArgumentException("Manifiesto demasiado grande");
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!"aetherium:client_manifest".equals(root.get("schema").getAsString()))
                throw new IllegalArgumentException("Esquema no compatible");
            if (root.get("schemaVersion").getAsInt() != 1)
                throw new IllegalArgumentException("Versión de manifiesto no compatible");

            long nextRevision = root.has("revision") ? root.get("revision").getAsLong() : 0L;
            JsonObject ui = root.getAsJsonObject("ui");
            JsonArray menus = ui == null ? null : ui.getAsJsonArray("menus");
            List<MenuButton> parsed = new ArrayList<>();
            if (menus != null) {
                for (JsonElement menuElement : menus) {
                    JsonObject menu = menuElement.getAsJsonObject();
                    if (!"player.main".equals(menu.get("id").getAsString())) continue;
                    JsonArray components = menu.getAsJsonArray("components");
                    if (components == null) continue;
                    for (JsonElement componentElement : components) {
                        JsonObject component = componentElement.getAsJsonObject();
                        if (!"button".equals(component.get("type").getAsString())) continue;
                        boolean visible = !component.has("visible") || component.get("visible").getAsBoolean();
                        if (!visible) continue;
                        String id = component.get("id").getAsString();
                        String label = component.has("label") ? component.get("label").getAsString() : id;
                        int order = component.has("order") ? component.get("order").getAsInt() : 100;
                        String actionType = "none";
                        String target = "";
                        if (component.has("action") && component.get("action").isJsonObject()) {
                            JsonObject action = component.getAsJsonObject("action");
                            actionType = action.has("type") ? action.get("type").getAsString() : "none";
                            target = action.has("target") ? action.get("target").getAsString() : "";
                        }
                        parsed.add(new MenuButton(id, label, order, actionType, target));
                    }
                    break;
                }
            }
            parsed.sort(Comparator.comparingInt(MenuButton::order).thenComparing(MenuButton::id));
            mainMenu = List.copyOf(parsed);
            revision = nextRevision;
            Map<String, List<String>> nextBenefits = new HashMap<>();
            if (root.has("ranks")) {
                for (Map.Entry<String, JsonElement> rank : root.getAsJsonObject("ranks").entrySet()) {
                    List<String> lines = new ArrayList<>();
                    for (JsonElement line : rank.getValue().getAsJsonArray()) lines.add(line.getAsString());
                    nextBenefits.put(rank.getKey(), List.copyOf(lines));
                }
            }
            rankBenefits = Map.copyOf(nextBenefits);
            Map<String, List<SectionButton>> nextSections = new HashMap<>();
            if (root.has("sections")) {
                for (Map.Entry<String, JsonElement> section : root.getAsJsonObject("sections").entrySet()) {
                    List<SectionButton> buttons = new ArrayList<>();
                    for (JsonElement element : section.getValue().getAsJsonArray()) {
                        JsonObject button = element.getAsJsonObject();
                        buttons.add(new SectionButton(button.get("name").getAsString(),
                                button.get("action").getAsString()));
                    }
                    nextSections.put(section.getKey(), List.copyOf(buttons));
                }
            }
            sections = Map.copyOf(nextSections);
            playerRank = root.has("playerRank") ? root.get("playerRank").getAsString() : "";
            RemoteAssets.apply(root.getAsJsonArray("assets"));
            Season.apply(root.get("season"));
            ServerScreens.apply(root.get("screens"));
            status = "Configuración recibida · revisión " + nextRevision;
        } catch (Exception exception) {
            status = "Manifiesto rechazado: " + exception.getMessage();
        }
    }

    static void reset() {
        mainMenu = List.of();
        revision = 0L;
        status = "Sin configuración dinámica";
        rankBenefits = Map.of();
        playerRank = "";
        sections = Map.of();
        profile = null;
        Season.clear();
        ServerScreens.clear();
    }

    public static List<SectionButton> section(String id) { return sections.getOrDefault(id, List.of()); }
    public static PlayerProfilePayload profile() { return profile; }
    static void profile(PlayerProfilePayload value) { profile = value; }

    public static List<String> benefits(String rank) { return rankBenefits.getOrDefault(rank, List.of()); }
    public static String playerRank() { return playerRank; }

    public static List<MenuButton> mainMenu() { return mainMenu; }
    public static long revision() { return revision; }
    public static String status() { return status; }

    public record SectionButton(String name, String action) {}

    public record MenuButton(String id, String label, int order, String actionType, String target) {}
}
