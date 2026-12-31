package com.aetherium.control;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mercado de jugadores en la interfaz. Economy no tiene canal propio para él, así que CONTROL solo
 * lee las ofertas y para vender, comprar, cancelar o reclamar ejecuta "/mercado" como el propio
 * jugador: Economy conserva los permisos, los cobros y las entregas.
 */
final class PlayerMarket implements PluginMessageListener, Listener {
    private static final String DATA = "aetherium:players_data";
    private static final String REQUEST = "aetherium:players_request";
    private static final String ACTION = "aetherium:players_action";

    private record View(boolean mine, int page, int size) {}

    private final AetheriumControlPlugin plugin;
    private final Map<UUID, View> viewing = new HashMap<>();
    private final Map<UUID, Long> lastRequest = new HashMap<>();
    private final Map<UUID, Long> lastAction = new HashMap<>();

    PlayerMarket(AetheriumControlPlugin plugin) {
        this.plugin = plugin;
    }

    void register() {
        var messenger = Bukkit.getMessenger();
        messenger.registerOutgoingPluginChannel(plugin, DATA);
        messenger.registerIncomingPluginChannel(plugin, REQUEST, this);
        messenger.registerIncomingPluginChannel(plugin, ACTION, this);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        String value = Wire.decode(message);
        if (value == null) return;
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (channel.equals(REQUEST)) {
            if (!value.matches("(ver|mis)\\|[0-9]{1,4}\\|[1-6]")) return;
            if (now - lastRequest.getOrDefault(id, 0L) < 200L) return;
            lastRequest.put(id, now);
            String[] parts = value.split("\\|");
            View view = new View(parts[0].equals("mis"), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
            viewing.put(id, view);
            send(player, view);
        } else if (channel.equals(ACTION)) {
            if (!value.matches("reclamar|(vender|comprar|cancelar)\\|[1-9][0-9]{0,17}")) return;
            if (now - lastAction.getOrDefault(id, 0L) < 1000L) return;
            lastAction.put(id, now);
            player.performCommand("mercado " + value.replace('|', ' '));
            // Los comandos de Economy trabajan en segundo plano: la lista se refresca un segundo después.
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                View view = viewing.get(player.getUniqueId());
                if (player.isOnline() && view != null) send(player, view);
            }, 20L);
        }
    }

    private void send(Player player, View view) {
        Plugin economy = Bukkit.getPluginManager().getPlugin("AetheriumEconomy");
        if (economy == null || !economy.isEnabled()) {
            reply(player, view, new JsonArray(), false, 0, "AetheriumEconomy no está instalado.");
            return;
        }
        UUID viewer = player.getUniqueId();
        Object market;
        try {
            Field field = economy.getClass().getDeclaredField("playerMarket");
            field.setAccessible(true);
            market = field.get(economy);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().warning("Mercado de jugadores no disponible: " + exception);
            market = null;
        }
        if (market == null) {
            reply(player, view, new JsonArray(), false, 0, "Esta versión de Economy no tiene mercado compatible.");
            return;
        }
        Object service = market;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            JsonArray listings = new JsonArray();
            boolean more = false;
            int pending = 0;
            String message = "";
            try {
                Class<?> type = service.getClass();
                List<?> found;
                if (view.mine()) {
                    Method mine = type.getMethod("mine", UUID.class);
                    List<?> all = (List<?>) mine.invoke(service, viewer);
                    int from = Math.min(all.size(), view.page() * view.size());
                    int to = Math.min(all.size(), from + view.size());
                    found = all.subList(from, to);
                    more = to < all.size();
                } else {
                    // Se pide una de más para saber si hay página siguiente.
                    Method browse = type.getMethod("browse", int.class, int.class);
                    List<?> all = (List<?>) browse.invoke(service, view.size() + 1, view.page() * view.size());
                    more = all.size() > view.size();
                    found = all.subList(0, Math.min(all.size(), view.size()));
                }
                for (Object listing : found) {
                    UUID seller = (UUID) read(listing, "seller");
                    JsonObject entry = new JsonObject();
                    entry.addProperty("id", (Number) read(listing, "id"));
                    entry.addProperty("label", (String) read(listing, "label"));
                    entry.addProperty("quantity", (Number) read(listing, "quantity"));
                    entry.addProperty("price", (Number) read(listing, "priceAc"));
                    String name = Bukkit.getOfflinePlayer(seller).getName();
                    entry.addProperty("seller", name == null ? "Jugador" : name);
                    entry.addProperty("mine", seller.equals(viewer));
                    listings.add(entry);
                }
                pending = ((List<?>) type.getMethod("pending", UUID.class).invoke(service, viewer)).size();
            } catch (ReflectiveOperationException | RuntimeException exception) {
                plugin.getLogger().warning("No se pudo leer el mercado: "
                        + (exception.getCause() == null ? exception : exception.getCause()));
                message = "No se pudo leer el mercado.";
            }
            boolean hasMore = more;
            int waiting = pending;
            String text = message;
            if (!plugin.isEnabled()) return;
            Bukkit.getScheduler().runTask(plugin, () -> reply(player, view, listings, hasMore, waiting, text));
        });
    }

    private static Object read(Object record, String accessor) throws ReflectiveOperationException {
        return record.getClass().getMethod(accessor).invoke(record);
    }

    private void reply(Player player, View view, JsonArray listings, boolean more, int pending, String message) {
        if (!player.isOnline()) return;
        JsonObject json = new JsonObject();
        json.addProperty("mine", view.mine());
        json.addProperty("page", view.page());
        json.addProperty("more", more);
        json.addProperty("pending", pending);
        json.add("listings", listings);
        json.addProperty("message", message);
        player.sendPluginMessage(plugin, DATA, Wire.encode(json.toString()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        viewing.remove(id);
        lastRequest.remove(id);
        lastAction.remove(id);
    }
}
