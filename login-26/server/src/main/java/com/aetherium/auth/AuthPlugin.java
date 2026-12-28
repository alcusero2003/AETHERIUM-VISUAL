package com.aetherium.auth;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** El jugador no puede hacer nada hasta registrarse o iniciar sesión. */
public final class AuthPlugin extends JavaPlugin implements Listener, PluginMessageListener {
    private static final String STATE = "aetherium:auth";
    private static final String ACTION = "aetherium:auth_action";
    private static final String LOADING = "aetherium:loading";

    /** Estado de una conexión que todavía no se ha identificado. */
    private static final class Session {
        long lastAttempt;
        boolean busy;
    }

    private final Map<UUID, Session> locked = new HashMap<>();
    private final Set<UUID> lockedSnapshot = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** Reconectar no borra los fallos. */
    private final Attempts attempts = new Attempts(System::currentTimeMillis);
    /** Hasta cuándo dura la pantalla de carga de cada jugador. */
    private final Map<UUID, Long> loading = new HashMap<>();
    private final Set<String> reserved = new HashSet<>();
    private File file;
    private YamlConfiguration accounts;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        file = new File(getDataFolder(), "accounts.yml");
        accounts = YamlConfiguration.loadConfiguration(file);
        getServer().getMessenger().registerOutgoingPluginChannel(this, STATE);
        getServer().getMessenger().registerOutgoingPluginChannel(this, LOADING);
        getServer().getMessenger().registerIncomingPluginChannel(this, ACTION, this);
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getOnlinePlayers().forEach(this::lock);
    }

    private void lock(Player player) {
        Session session = new Session();
        locked.put(player.getUniqueId(), session);
        lockedSnapshot.add(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (locked.get(player.getUniqueId()) == session && player.isOnline()) {
                player.kick(Component.text("No iniciaste sesión a tiempo. Necesitas el mod AETHERIUM Login."));
            }
        }, getConfig().getLong("segundos_para_entrar", 180) * 20L);
    }

    private void state(Player player, boolean authenticated, String message) {
        player.sendPluginMessage(this, STATE, Wire.state(authenticated, message));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        lock(event.getPlayer());
        event.getPlayer().sendMessage("Regístrate o inicia sesión con el mod AETHERIUM Login.");
    }

    /** El cliente avisa de que escucha el canal: ya puede recibir el estado. */
    @EventHandler
    public void onChannel(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(STATE) && locked.containsKey(event.getPlayer().getUniqueId())) {
            state(event.getPlayer(), false, "");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        locked.remove(event.getPlayer().getUniqueId());
        lockedSnapshot.remove(event.getPlayer().getUniqueId());
        loading.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        Session session = locked.get(player.getUniqueId());
        Wire.Action request = Wire.action(message);
        if (!channel.equals(ACTION) || session == null || request == null) return;
        long now = System.currentTimeMillis();
        if (session.busy || now - session.lastAttempt < 1500L) return;
        session.lastAttempt = now;
        if (request.action() == 1) register(player, session, request.name(), request.password());
        else if (request.action() == 2) login(player, session, request.name(), request.password());
    }

    private void register(Player player, Session session, String name, String password) {
        String path = player.getUniqueId().toString();
        String key = name.toLowerCase(Locale.ROOT);
        if (accounts.contains(path)) {
            state(player, false, "Ya tienes una cuenta. Usa Iniciar Sesión.");
            return;
        }
        if (!name.matches("[A-Za-z0-9_]{3,20}")) {
            state(player, false, "Nombre: 3 a 20 letras, números o _.");
            return;
        }
        String problem = Passwords.problem(password);
        if (problem != null) {
            state(player, false, problem);
            return;
        }
        boolean taken = accounts.getKeys(false).stream()
                .anyMatch(id -> key.equalsIgnoreCase(accounts.getString(id + ".nombre")));
        if (taken || !reserved.add(key)) {
            state(player, false, "Ese nombre de cuenta ya está en uso.");
            return;
        }
        session.busy = true;
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            String hash = Passwords.hash(password);
            Bukkit.getScheduler().runTask(this, () -> {
                reserved.remove(key);
                session.busy = false;
                if (locked.get(player.getUniqueId()) != session) return;
                accounts.set(path + ".nombre", name);
                accounts.set(path + ".hash", hash);
                if (!save()) {
                    accounts.set(path, null);
                    state(player, false, "No se pudo guardar la cuenta. Avisa al administrador.");
                    return;
                }
                unlock(player, "Cuenta creada. ¡Bienvenido!");
            });
        });
    }

    private void login(Player player, Session session, String name, String password) {
        String path = player.getUniqueId().toString();
        String storedName = accounts.getString(path + ".nombre");
        String storedHash = accounts.getString(path + ".hash");
        if (storedName == null || storedHash == null) {
            state(player, false, "No tienes cuenta. Regístrate primero.");
            return;
        }
        if (password.length() > 64) return;
        session.busy = true;
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            boolean valid = Passwords.matches(password, storedHash) && storedName.equalsIgnoreCase(name);
            Bukkit.getScheduler().runTask(this, () -> {
                session.busy = false;
                if (locked.get(player.getUniqueId()) != session) return;
                if (!player.isOnline() || player.getAddress() == null) return;
                if (valid) {
                    attempts.success(address(player), player.getUniqueId());
                    unlock(player, "Sesión iniciada.");
                    return;
                }
                if (attempts.fail(address(player), player.getUniqueId())) {
                    player.kick(Component.text("Demasiados intentos. Espera 5 minutos."));
                } else {
                    state(player, false, "Usuario o contraseña incorrectos.");
                }
            });
        });
    }

    private static InetAddress address(Player player) {
        return player.getAddress().getAddress();
    }

    @EventHandler
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (attempts.blocked(event.getAddress(), event.getUniqueId())) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Component.text("Demasiados intentos. Espera 5 minutos."));
        }
    }

    private void unlock(Player player, String message) {
        locked.remove(player.getUniqueId());
        lockedSnapshot.remove(player.getUniqueId());
        state(player, true, message);
        player.sendMessage(message);
        if (getConfig().getBoolean("carga.al_entrar", true)) load(player, getConfig().getInt("carga.segundos", 20));
    }

    /** Muestra la pantalla de carga y protege al jugador mientras dura. */
    private void load(Player player, int wanted) {
        int seconds = Math.min(wanted, 120);
        if (seconds <= 0 || loadingNow(player.getUniqueId())
                || !player.getListeningPluginChannels().contains(LOADING)) return;
        loading.put(player.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
        getLogger().info("Pantalla de carga para " + player.getName() + ": " + seconds + " s");
        player.sendPluginMessage(this, LOADING, java.nio.ByteBuffer.allocate(4).putInt(seconds).array());
    }

    private boolean loadingNow(UUID id) {
        Long until = loading.get(id);
        return until != null && System.currentTimeMillis() < until;
    }

    private boolean held(UUID id) {
        return locked.containsKey(id) || loadingNow(id);
    }

    /** /tp a un jugador o lugar lejano, y cualquier cambio de mundo. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTravel(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (held(player.getUniqueId()) || event.getTo() == null) return;
        boolean otherWorld = !event.getFrom().getWorld().equals(event.getTo().getWorld());
        boolean requested = event.getCause() == PlayerTeleportEvent.TeleportCause.COMMAND
                || event.getCause() == PlayerTeleportEvent.TeleportCause.PLUGIN;
        boolean farTeleport = requested && !otherWorld && event.getFrom().distanceSquared(event.getTo()) > 16 * 16;
        if ((otherWorld && getConfig().getBoolean("carga.al_cambiar_de_mundo", true))
                || (farTeleport && getConfig().getBoolean("carga.al_teletransportar", true))) {
            // Un tick después: primero llega el viaje y luego la pantalla.
            Bukkit.getScheduler().runTask(this, () -> {
                if (player.isOnline()) load(player, getConfig().getInt("carga.segundos_viaje", 5));
            });
        }
    }

    private boolean save() {
        try {
            accounts.save(file);
            return true;
        } catch (IOException exception) {
            getLogger().severe("No se pudo guardar accounts.yml: " + exception.getMessage());
            return false;
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 2 || !args[0].equalsIgnoreCase("reset")) {
            sender.sendMessage("Uso: /aethauth reset <jugador>");
            return true;
        }
        var target = Bukkit.getOfflinePlayerIfCached(args[1]);
        if (target == null || !accounts.contains(target.getUniqueId().toString())) {
            sender.sendMessage("Ese jugador no tiene cuenta.");
            return true;
        }
        accounts.set(target.getUniqueId().toString(), null);
        sender.sendMessage(save() ? "Cuenta borrada. Podrá registrarse de nuevo." : "No se pudo guardar el cambio.");
        return true;
    }

    // --- Bloqueos mientras no haya sesión ---

    private void block(Entity entity, Cancellable event) {
        if (entity != null && held(entity.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onMove(PlayerMoveEvent event) {
        if (held(event.getPlayer().getUniqueId()) && event.hasChangedPosition()) {
            // Se permite caer para no expulsar a quien entró en el aire.
            var to = event.getFrom().clone();
            if (event.getTo().getY() < to.getY()) to.setY(event.getTo().getY());
            event.setTo(to);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST) public void on(PlayerTeleportEvent e) {
        if (e.getCause() == PlayerTeleportEvent.TeleportCause.ENDER_PEARL) block(e.getPlayer(), e);
    }
    @EventHandler(priority = EventPriority.LOWEST) public void on(BlockBreakEvent e) { block(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(BlockPlaceEvent e) { block(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(PlayerInteractEvent e) { block(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(PlayerInteractEntityEvent e) { block(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(PlayerDropItemEvent e) { block(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(PlayerSwapHandItemsEvent e) { block(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(EntityPickupItemEvent e) { block(e.getEntity(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(EntityDamageEvent e) { block(e.getEntity(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(EntityDamageByEntityEvent e) { block(e.getDamager(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(EntityTargetEvent e) { block(e.getTarget(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(InventoryOpenEvent e) { block(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(InventoryClickEvent e) { block(e.getWhoClicked(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(PlayerCommandPreprocessEvent e) { block(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(AsyncChatEvent e) {
        // Evento asíncrono: la consulta se hace sobre una copia segura.
        if (lockedSnapshot.contains(e.getPlayer().getUniqueId())) e.setCancelled(true);
    }
}
