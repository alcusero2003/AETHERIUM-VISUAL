package com.aetherium.visual.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lo último que han enviado los plugins. El cliente solo lo muestra. */
public final class GameData {
    public record Option(String id, String name, String description, String detail, String passive) {}
    public record Character(String raceId, String raceName, String classId, String className,
                            int level, boolean canSelect) {}
    public record Skill(String id, String name, String description, int unlockLevel, int energy, int cooldown) {}
    public record Skills(String className, int level, List<Skill> skills, String[] slots) {
        public Skill inSlot(int slot) {
            for (Skill skill : skills) if (skill.id().equals(slots[slot - 1])) return skill;
            return null;
        }
    }
    public record Entry(String id, String name) {}
    public record MaterialGroup(String id, String name, String icon, int count) {}
    public record Item(String material, long price, long stock) {}
    public record Shop(List<Entry> shops, String shop, List<Item> items, String message, int page, int pages,
                       String category, String group, List<MaterialGroup> groups) {}

    static Character character;
    static List<Option> races = List.of();
    static List<Option> classes = List.of();
    static Skills skills;
    static Shop shop;
    static final Map<String, Long> cooldowns = new HashMap<>();

    private GameData() {}

    static void reset() {
        character = null;
        races = List.of();
        classes = List.of();
        skills = null;
        shop = null;
        cooldowns.clear();
    }

    static void character(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            character = new Character(text(o, "raceId"), text(o, "raceName"), text(o, "classId"),
                    text(o, "className"), (int) number(o, "classLevel"),
                    o.has("canSelect") && o.get("canSelect").getAsBoolean());
        } catch (RuntimeException exception) {
            warn(exception);
        }
    }

    static List<Option> options(String json, List<Option> previous) {
        try {
            List<Option> result = new ArrayList<>();
            for (JsonElement element : JsonParser.parseString(json).getAsJsonArray()) {
                JsonObject o = element.getAsJsonObject();
                result.add(new Option(text(o, "id"), text(o, "name"), text(o, "description"),
                        text(o, "detail"), text(o, "passive")));
            }
            return List.copyOf(result);
        } catch (RuntimeException exception) {
            warn(exception);
            return previous;
        }
    }

    static void skills(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            List<Skill> list = new ArrayList<>();
            for (JsonElement element : o.getAsJsonArray("skills")) {
                JsonObject s = element.getAsJsonObject();
                list.add(new Skill(text(s, "id"), text(s, "name"), text(s, "description"),
                        (int) number(s, "unlockLevel"), (int) number(s, "energyCost"), (int) number(s, "cooldown")));
            }
            JsonObject assigned = o.getAsJsonObject("slots");
            String[] slots = new String[9];
            for (int i = 0; i < 9; i++) slots[i] = text(assigned, String.valueOf(i + 1));
            skills = new Skills(text(o, "className"), (int) number(o, "level"), List.copyOf(list), slots);
        } catch (RuntimeException exception) {
            warn(exception);
        }
    }

    static void shop(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            List<Entry> shops = new ArrayList<>();
            for (JsonElement element : o.getAsJsonArray("shops")) {
                JsonObject s = element.getAsJsonObject();
                shops.add(new Entry(text(s, "id"), text(s, "name")));
            }
            List<Item> items = new ArrayList<>();
            for (JsonElement element : o.getAsJsonArray("items")) {
                JsonObject s = element.getAsJsonObject();
                items.add(new Item(text(s, "item"), number(s, "price"), number(s, "stock")));
            }
            List<MaterialGroup> groups = new ArrayList<>();
            JsonArray groupArray = o.has("groups") && o.get("groups").isJsonArray()
                    ? o.getAsJsonArray("groups") : new JsonArray();
            for (JsonElement element : groupArray) {
                JsonObject g = element.getAsJsonObject();
                groups.add(new MaterialGroup(text(g, "id"), text(g, "name"), text(g, "icon"),
                        (int) number(g, "count")));
            }
            shop = new Shop(List.copyOf(shops), text(o, "shop"), List.copyOf(items), text(o, "message"),
                    (int) number(o, "page"), Math.max(1, (int) number(o, "pages")),
                    text(o, "category").isBlank() ? "TODO" : text(o, "category"),
                    text(o, "group"), List.copyOf(groups));
        } catch (RuntimeException exception) {
            warn(exception);
        }
    }

    static void chat(String message) {
        String clean = message.replaceAll("§.", "");
        if (skills == null || !clean.startsWith("Habilidad activada: ")) return;
        for (Skill skill : skills.skills()) {
            if (skill.cooldown() > 0 && clean.startsWith("Habilidad activada: " + skill.name() + " (")) {
                cooldowns.put(skill.id(), System.currentTimeMillis() + skill.cooldown() * 1000L);
            }
        }
    }

    private static String text(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    private static long number(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsLong() : 0L;
    }

    private static void warn(RuntimeException exception) {
        System.err.println("[AETHERIUM Visual] Datos del servidor no válidos: " + exception.getMessage());
    }
}
