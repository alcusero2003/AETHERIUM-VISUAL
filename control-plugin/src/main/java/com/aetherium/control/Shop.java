package com.aetherium.control;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tienda visual sobre la API NpcMarketApi de AetheriumEconomy. CONTROL solo lee precios y stock;
 * la compra se hace con /tienda, así que Economy valida saldo, stock y permisos.
 */
final class Shop implements PluginMessageListener, Listener {
    private static final String DATA = "aetherium:shop";
    private static final String REQUEST = "aetherium:shop_request";
    private static final String BUY = "aetherium:shop_buy";
    private static final int MAX_ITEMS = 60;

    private final AetheriumControlPlugin plugin;
    private final Map<UUID, Long> lastRequest = new HashMap<>();
    private final Map<UUID, Long> lastBuy = new HashMap<>();
    private final Map<UUID, String> viewing = new HashMap<>();
    private final Map<UUID, Integer> viewingPage = new HashMap<>();

    Shop(AetheriumControlPlugin plugin) {
        this.plugin = plugin;
    }

    void register() {
        var messenger = Bukkit.getMessenger();
        messenger.registerOutgoingPluginChannel(plugin, DATA);
        messenger.registerIncomingPluginChannel(plugin, REQUEST, this);
        messenger.registerIncomingPluginChannel(plugin, BUY, this);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        String value = Wire.decode(message);
        if (value == null) return;
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (channel.equals(REQUEST)) {
            if (now - lastRequest.getOrDefault(id, 0L) < 500L) return;
            lastRequest.put(id, now);
            sendShop(player, value);
        } else if (channel.equals(BUY)) {
            if (now - lastBuy.getOrDefault(id, 0L) < 1000L) return;
            lastBuy.put(id, now);
            buy(player, value);
        }
    }

    private void buy(Player player, String order) {
        if (order.equals("reclamar")) {
            player.performCommand("tienda reclamar");
            return;
        }
        String[] parts = order.split("\\|");
        if (parts.length != 3 || !shops().containsKey(parts[0]) || !parts[1].matches("[A-Z0-9_]{1,64}")
                || !parts[2].matches("[0-9]{1,2}")) return;
        Material material = Material.matchMaterial(parts[1]);
        int quantity = Integer.parseInt(parts[2]);
        if (material == null || material.isAir() || quantity < 1 || quantity > material.getMaxStackSize()) return;
        player.performCommand("tienda comprar " + parts[0] + " " + parts[1] + " " + quantity);
        // Economy confirma en segundo plano: se actualiza el stock un segundo después.
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && parts[0].equals(viewing.get(player.getUniqueId()))) sendShop(player, parts[0] + "|" + viewingPage.getOrDefault(player.getUniqueId(), 0));
        }, 20L);
    }

    /** Tiendas de config.yml (id → nombre). El id debe ser válido para Economy. */
    private Map<String, String> shops() {
        Map<String, String> result = new java.util.LinkedHashMap<>();
        for (Map<?, ?> entry : plugin.getConfig().getMapList("tiendas")) {
            Object id = entry.get("id");
            Object name = entry.get("nombre");
            if (id == null || !id.toString().matches("[a-z0-9_.:-]{2,96}")) continue;
            result.put(id.toString(), name == null ? id.toString() : name.toString());
        }
        // Compatibilidad con instalaciones existentes cuyo config.yml todavía tenga tiendas: [].
        if (Bukkit.getPluginManager().isPluginEnabled("AetheriumEconomy")) {
            result.putIfAbsent("aetherium:vanilla", "Tienda general");
        }
        return result;
    }

    private void sendShop(Player player, String wanted) {
        String[] request = (wanted == null ? "" : wanted).split("\\|", 2);
        String requestedShop = request.length == 0 ? "" : request[0];
        int requestedPage = 0;
        if (request.length > 1) {
            try { requestedPage = Math.max(0, Math.min(10_000, Integer.parseInt(request[1]))); }
            catch (NumberFormatException ignored) { requestedPage = 0; }
        }
        final int page = requestedPage;
        Map<String, String> shops = shops();
        if (shops.isEmpty()) {
            reply(player, shops, "", 0, 1, new JsonArray(), "El servidor no tiene tiendas configuradas.");
            return;
        }
        String shop = shops.containsKey(requestedShop) ? requestedShop : shops.keySet().iterator().next();
        viewing.put(player.getUniqueId(), shop);
        viewingPage.put(player.getUniqueId(), page);

        Plugin economy = Bukkit.getPluginManager().getPlugin("AetheriumEconomy");
        if (economy == null || !economy.isEnabled()) {
            reply(player, shops, shop, 0, 1, new JsonArray(), "AetheriumEconomy no está instalado.");
            return;
        }
        try {
            Class<?> api = Class.forName("com.aetherium.economy.shop.NpcMarketApi", true,
                    economy.getClass().getClassLoader());
            RegisteredServiceProvider<?> registration = Bukkit.getServicesManager().getRegistration(api);
            if (registration == null) {
                reply(player, shops, shop, 0, 1, new JsonArray(), "Esta versión de Economy no tiene mercados.");
                return;
            }
            Object market = registration.getProvider();
            Method stockSnapshot = api.getMethod("stockSnapshot", String.class);
            Method quote = api.getMethod("quote", String.class, String.class, long.class);
            // SQLite se consulta fuera del hilo principal; se envía una página acotada para respetar el límite
            // de 32 KiB de plugin messaging sin truncar el catálogo vanilla completo.
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                JsonArray items = new JsonArray();
                String message = "";
                int pages = 1;
                int safePage = 0;
                try {
                    Map<?, ?> stock = (Map<?, ?>) stockSnapshot.invoke(market, shop);
                    List<String> materials = new ArrayList<>();
                    stock.keySet().forEach(key -> materials.add(key.toString()));
                    materials.sort(null);
                    pages = Math.max(1, (materials.size() + MAX_ITEMS - 1) / MAX_ITEMS);
                    safePage = Math.min(page, pages - 1);
                    int start = safePage * MAX_ITEMS;
                    int end = Math.min(materials.size(), start + MAX_ITEMS);
                    for (int i = start; i < end; i++) {
                        String material = materials.get(i);
                        long available = ((Number) stock.get(material)).longValue();
                        long price = 0L;
                        if (available > 0) {
                            Object result = quote.invoke(market, shop, material, 1L);
                            price = ((Number) result.getClass().getMethod("unitPriceAc").invoke(result)).longValue();
                        }
                        JsonObject item = new JsonObject();
                        item.addProperty("item", material);
                        item.addProperty("price", price);
                        item.addProperty("stock", available);
                        items.add(item);
                    }
                    if (materials.isEmpty()) message = "Esta tienda no tiene artículos.";
                } catch (ReflectiveOperationException | RuntimeException exception) {
                    plugin.getLogger().warning("No se pudo leer la tienda " + shop + ": "
                            + (exception.getCause() == null ? exception : exception.getCause()).getMessage());
                    message = "No se pudo leer la tienda.";
                }
                String text = message;
                int resultPage = safePage;
                int resultPages = pages;
                if (!plugin.isEnabled()) return;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        viewingPage.put(player.getUniqueId(), resultPage);
                        reply(player, shops, shop, resultPage, resultPages, items, text);
                    }
                });
            });
        } catch (ReflectiveOperationException exception) {
            reply(player, shops, shop, 0, 1, new JsonArray(), "Esta versión de Economy no tiene mercados.");
        }
    }

    private void reply(Player player, Map<String, String> shops, String shop, int page, int pages,
                       JsonArray items, String message) {
        if (!player.isOnline()) return;
        JsonObject json = new JsonObject();
        JsonArray list = new JsonArray();
        shops.forEach((id, name) -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", id);
            entry.addProperty("name", name);
            list.add(entry);
        });
        json.add("shops", list);
        json.addProperty("shop", shop);
        json.addProperty("page", page);
        json.addProperty("pages", pages);
        json.add("items", items);
        json.addProperty("message", message);
        player.sendPluginMessage(plugin, DATA, Wire.encode(json.toString()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        lastRequest.remove(id);
        lastBuy.remove(id);
        viewing.remove(id);
        viewingPage.remove(id);
    }
}
