package com.aetherium.control;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Locale;

/**
 * Ranuras de anillo (0), capa (1) y gemas (2 a 6) del inventario RPG. Se guardan en los datos del
 * propio jugador, así se escriben junto con su inventario y no se pueden duplicar al reconectar.
 */
final class ExtraSlots implements PluginMessageListener {
    private static final String STATE = "aetherium:extra_slots";
    private static final String CLICK = "aetherium:extra_click";
    private static final int COUNT = 7;
    private static final int MAX_ITEM_BYTES = 8_000;

    private final AetheriumControlPlugin plugin;

    ExtraSlots(AetheriumControlPlugin plugin) {
        this.plugin = plugin;
    }

    void register() {
        Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, STATE);
        Bukkit.getMessenger().registerIncomingPluginChannel(plugin, CLICK, this);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals(CLICK) || message.length != 1) return;
        int slot = message[0];
        if (slot >= 0 && slot < COUNT) click(player, slot);
        send(player);
    }

    private NamespacedKey key(int slot) {
        return new NamespacedKey(plugin, "ranura_" + slot);
    }

    private byte[] stored(Player player, int slot) {
        byte[] data = player.getPersistentDataContainer().get(key(slot), PersistentDataType.BYTE_ARRAY);
        return data == null ? new byte[0] : data;
    }

    /** Mueve entre el cursor y la ranura; solo con el inventario propio y fuera de creativo. */
    private void click(Player player, int slot) {
        if (player.isDead() || player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR
                || player.getOpenInventory().getType() != InventoryType.CRAFTING) return;
        ItemStack cursor = player.getItemOnCursor();
        byte[] data = stored(player, slot);
        ItemStack current = data.length == 0 ? null : ItemStack.deserializeBytes(data);
        var container = player.getPersistentDataContainer();
        if (cursor.isEmpty()) {
            if (current == null) return;
            container.remove(key(slot));
            player.setItemOnCursor(current);
            return;
        }
        String type = slot == 0 ? "anillo" : slot == 1 ? "capa" : "gema";
        if (!accepts(type, cursor)) {
            player.sendActionBar(Component.text("Ese objeto no va en la ranura de " + type + "."));
            return;
        }
        // La ranura guarda una sola unidad; con una pila en el cursor no se puede intercambiar.
        if (current != null && cursor.getAmount() > 1) return;
        ItemStack one = cursor.asOne();
        byte[] bytes = one.serializeAsBytes();
        if (bytes.length > MAX_ITEM_BYTES) {
            player.sendActionBar(Component.text("Ese objeto tiene demasiados datos para esta ranura."));
            return;
        }
        ItemStack rest = current;
        if (rest == null) {
            rest = cursor.clone();
            rest.setAmount(cursor.getAmount() - 1);
        }
        container.set(key(slot), PersistentDataType.BYTE_ARRAY, bytes);
        player.setItemOnCursor(rest);
    }

    /** config.yml "ranuras.<tipo>": por material, por palabra del nombre o por la marca aetherium:ranura. */
    private boolean accepts(String type, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String tag = meta.getPersistentDataContainer()
                    .get(new NamespacedKey("aetherium", "ranura"), PersistentDataType.STRING);
            if (tag != null) return tag.equalsIgnoreCase(type);
        }
        List<String> materials = list(type, "materiales", switch (type) {
            case "capa" -> List.of("ELYTRA");
            case "gema" -> List.of("DIAMOND", "EMERALD", "AMETHYST_SHARD", "LAPIS_LAZULI", "QUARTZ");
            default -> List.of();
        });
        if (materials.stream().anyMatch(name -> name.equalsIgnoreCase(item.getType().name()))) return true;
        if (meta == null || meta.displayName() == null) return false;
        String name = PlainTextComponentSerializer.plainText().serialize(meta.displayName()).toLowerCase(Locale.ROOT);
        List<String> words = list(type, "palabras", switch (type) {
            case "anillo" -> List.of("anillo", "ring");
            case "capa" -> List.of("capa", "alas", "cape", "wings");
            default -> List.of("gema", "gem");
        });
        for (String word : name.split("[^\\p{L}]+")) {
            if (words.stream().anyMatch(word::equalsIgnoreCase)) return true;
        }
        return false;
    }

    private List<String> list(String type, String field, List<String> fallback) {
        String path = "ranuras." + type + "." + field;
        return plugin.getConfig().isSet(path) ? plugin.getConfig().getStringList(path) : fallback;
    }

    private void send(Player player) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(COUNT);
        for (int i = 0; i < COUNT; i++) {
            byte[] data = stored(player, i);
            int length = data.length;
            while ((length & ~0x7F) != 0) {
                out.write((length & 0x7F) | 0x80);
                length >>>= 7;
            }
            out.write(length);
            out.writeBytes(data);
        }
        player.sendPluginMessage(plugin, STATE, out.toByteArray());
    }
}
