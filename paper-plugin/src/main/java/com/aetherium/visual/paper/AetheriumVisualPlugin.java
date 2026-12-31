package com.aetherium.visual.paper;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class AetheriumVisualPlugin extends JavaPlugin implements Listener {
    private static final String CONTROL_CHANNEL = "aetherium:control";
    private static final String CLIENT_MANIFEST = "{\"schema\":\"aetherium:client_manifest\",\"schemaVersion\":1,\"revision\":2,\"ui\":{\"menus\":[{\"id\":\"player.main\",\"components\":["
            + button("profile", "Perfil", 10, "player.profile") + ","
            + button("inventory", "Inventario", 20, "player.inventory") + ","
            + button("races", "Razas", 30, "player.races") + ","
            + button("classes", "Clases", 40, "player.classes") + ","
            + button("skills", "Habilidades", 50, "player.skills") + ","
            + button("missions", "Misiones", 60, "player.missions") + ","
            + button("clans", "Clanes", 70, "player.clans") + ","
            + button("ranks", "Rangos", 80, "player.ranks") + ","
            + button("forge", "Forja", 90, "module.forge") + ","
            + button("bestiary", "Bestiario", 100, "player.bestiary") + ","
            + button("mounts", "Monturas", 110, "player.mounts") + ","
            + button("shop", "Tienda", 120, "module.economy.shop") + ","
            + button("auction", "Subasta", 130, "module.economy.auction") + ","
            + button("npc", "NPC", 140, "module.npc") + ","
            + button("settings", "Ajustes", 150, "player.settings") + ","
            + button("worlds", "Mundos", 160, "module.worlds") + ","
            + button("divinities", "Divinidades", 170, "module.divinities")
            + "]}]}}";
    // PBKDF2 hash; the password itself is never stored in the repository.
    private static final String PASSWORD_SALT = "m1nDqP/eipkE2uSe9nbGAQ==";
    private static final String PASSWORD_HASH = "3ujHQeurVbzs8tudNjVmqfw7mgXSb0gV7NqIONGi2fg=";
    private static final int ITERATIONS = 210000;

    private final Set<UUID> awaitingPassword = ConcurrentHashMap.newKeySet();
    private final Set<UUID> authenticated = ConcurrentHashMap.newKeySet();
    private final Map<UUID, String> openViews = new ConcurrentHashMap<>();

    private static String button(String id, String label, int order, String target) {
        return String.format(Locale.ROOT, "{\"type\":\"button\",\"id\":\"%s\",\"label\":\"%s\",\"order\":%d,\"visible\":true,\"action\":{\"type\":\"open_screen\",\"target\":\"%s\"}}", id, label, order, target);
    }

    private void sendManifest(Player player) {
        if (!player.isOnline()) return;
        // Si CONTROL está instalado, él publica el manifiesto; enviar otro lo pisaría.
        Plugin control = Bukkit.getPluginManager().getPlugin("AETHERIUM-Control");
        if (control != null && control.isEnabled()) return;
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            byte[] payload = CLIENT_MANIFEST.getBytes(StandardCharsets.UTF_8);
            int length = payload.length;
            while ((length & 0xFFFFFF80) != 0) {
                out.writeByte((length & 0x7F) | 0x80);
                length >>>= 7;
            }
            out.writeByte(length);
            out.write(payload);
            player.sendPluginMessage(this, CONTROL_CHANNEL, bytes.toByteArray());
        } catch (IOException exception) {
            getLogger().warning("No se pudo enviar el manifiesto visual: " + exception.getMessage());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(this, () -> sendManifest(event.getPlayer()), 20L);
    }

    @Override
    public void onEnable() {
        Objects.requireNonNull(getCommand("arquitecto")).setExecutor(this::handleArchitectCommand);
        Objects.requireNonNull(getCommand("visualsync")).setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof Player player)) { sender.sendMessage("Este comando solo puede usarse dentro del juego."); return true; }
            if (!player.isOp()) { player.sendMessage(Component.text("No tienes permiso.", NamedTextColor.RED)); return true; }
            sendManifest(player);
            player.sendMessage(Component.text("Configuración visual enviada.", NamedTextColor.GREEN));
            return true;
        });
        getServer().getMessenger().registerOutgoingPluginChannel(this, CONTROL_CHANNEL);
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("AETHERIUM-Visual iniciado. Menu de jugador: tecla E. Administracion: /arquitecto.");
    }

    @Override
    public void onDisable() {
        awaitingPassword.clear();
        authenticated.clear();
        openViews.clear();
        getServer().getMessenger().unregisterOutgoingPluginChannel(this, CONTROL_CHANNEL);
    }

    private boolean handleArchitectCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Este comando solo puede usarse dentro del juego.");
            return true;
        }
        if (!player.isOp()) {
            player.sendMessage(Component.text("No tienes permiso para acceder al Arquitecto.", NamedTextColor.RED));
            return true;
        }
        authenticated.remove(player.getUniqueId());
        awaitingPassword.add(player.getUniqueId());
        player.closeInventory();
        player.sendMessage(Component.text("ARQUITECTO | Escribe la contraseña en el chat. El mensaje será interceptado y no se publicará.", NamedTextColor.GOLD));
        return true;
    }

    @EventHandler
    public void onPasswordChat(AsyncChatEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (!awaitingPassword.remove(id)) return;
        event.setCancelled(true);
        String supplied = PlainTextComponentSerializer.plainText().serialize(event.message());
        boolean valid = verifyPassword(supplied);
        Bukkit.getScheduler().runTask(this, () -> {
            Player player = event.getPlayer();
            if (!player.isOnline()) return;
            if (valid && player.isOp()) {
                authenticated.add(id);
                player.sendMessage(Component.text("Acceso concedido. Bienvenido, Arquitecto.", NamedTextColor.GREEN));
                openMainPanel(player);
            } else {
                authenticated.remove(id);
                player.sendMessage(Component.text("Contraseña incorrecta. Acceso denegado.", NamedTextColor.RED));
            }
        });
    }

    private boolean verifyPassword(String supplied) {
        PBEKeySpec spec = new PBEKeySpec(supplied.toCharArray(),
                Base64.getDecoder().decode(PASSWORD_SALT), ITERATIONS, 256);
        try {
            byte[] calculated = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(calculated, Base64.getDecoder().decode(PASSWORD_HASH));
        } catch (Exception ex) {
            getLogger().severe("No se pudo verificar la clave del Arquitecto: " + ex.getMessage());
            return false;
        } finally {
            spec.clearPassword();
        }
    }

    private void openMainPanel(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("AETHERIUM | ARQUITECTO", NamedTextColor.DARK_PURPLE));
        inv.setItem(11, item(Material.BOOK, "§dPlugins instalados", "§7Ver estado de los plugins"));
        inv.setItem(13, item(Material.COMMAND_BLOCK, "§eComandos administrativos", "§7Ver comandos registrados"));
        inv.setItem(15, item(Material.BARRIER, "§cCerrar sesión", "§7Salir del panel"));
        openViews.put(player.getUniqueId(), "main");
        player.openInventory(inv);
    }

    private void openPlugins(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("ARQUITECTO | PLUGINS"));
        List<Plugin> plugins = Arrays.stream(Bukkit.getPluginManager().getPlugins())
                .sorted(Comparator.comparing(Plugin::getName, String.CASE_INSENSITIVE_ORDER)).toList();
        int slot = 0;
        for (Plugin plugin : plugins) {
            if (slot >= 45) break;
            inv.setItem(slot++, item(plugin.isEnabled() ? Material.LIME_DYE : Material.GRAY_DYE,
                    (plugin.isEnabled() ? "§a" : "§c") + plugin.getName(),
                    "§7Version: §f" + plugin.getDescription().getVersion(),
                    "§7Estado: " + (plugin.isEnabled() ? "§aActivo" : "§cInactivo")));
        }
        inv.setItem(49, item(Material.ARROW, "§fVolver"));
        openViews.put(player.getUniqueId(), "plugins");
        player.openInventory(inv);
    }

    private void openCommands(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("ARQUITECTO | COMANDOS"));
        SortedSet<String> commands = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Plugin plugin : Bukkit.getPluginManager().getPlugins()) {
            Map<String, Map<String, Object>> declared = plugin.getDescription().getCommands();
            if (declared != null) commands.addAll(declared.keySet());
        }
        int slot = 0;
        for (String command : commands) {
            if (slot >= 45) break;
            inv.setItem(slot++, item(Material.PAPER, "§e/" + command, "§7Comando declarado por un plugin"));
        }
        inv.setItem(49, item(Material.ARROW, "§fVolver"));
        openViews.put(player.getUniqueId(), "commands");
        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String view = openViews.get(player.getUniqueId());
        if (view == null) return;
        event.setCancelled(true);
        if (!authenticated.contains(player.getUniqueId()) || !player.isOp()) {
            player.closeInventory();
            openViews.remove(player.getUniqueId());
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        String title = clicked.getItemMeta().getDisplayName();
        if (view.equals("main")) {
            if (title.contains("Plugins")) openPlugins(player);
            else if (title.contains("Comandos")) openCommands(player);
            else if (title.contains("Cerrar")) {
                authenticated.remove(player.getUniqueId());
                openViews.remove(player.getUniqueId());
                player.closeInventory();
                player.sendMessage(Component.text("Sesión del Arquitecto cerrada.", NamedTextColor.GRAY));
            }
        } else if (title.contains("Volver")) {
            openMainPanel(player);
        } else if (view.equals("commands") && title.startsWith("§e/")) {
            player.closeInventory();
            player.sendMessage(Component.text("Comando disponible: " + title, NamedTextColor.YELLOW));
            player.sendMessage(Component.text("Ejecuta el comando desde el chat si tienes permisos.", NamedTextColor.GRAY));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        awaitingPassword.remove(id);
        authenticated.remove(id);
        openViews.remove(id);
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        stack.setItemMeta(meta);
        return stack;
    }
}