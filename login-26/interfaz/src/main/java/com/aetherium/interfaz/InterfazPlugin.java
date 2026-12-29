package com.aetherium.interfaz;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;

/** Envía al mod el contenido visual. No toca el registro ni la seguridad. */
public final class InterfazPlugin extends JavaPlugin implements Listener, PluginMessageListener {
    private static final String TEXT = "aetherium:ui";
    private static final String MANIFEST = "aetherium:ui_manifest";
    private static final String REQUEST = "aetherium:ui_asset_request";
    private static final String ASSET = "aetherium:ui_asset";
    private static final String[] BACKGROUNDS = {"bienvenida", "login", "registro", "carga"};
    private static final int CHUNK = 24_000;
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private static final int CHUNKS_PER_TICK = 2;

    private record Chunk(String sha256, int index, int total) {}

    private final Map<String, String> backgrounds = new LinkedHashMap<>();
    private final Map<String, byte[]> images = new HashMap<>();
    private final Map<UUID, Queue<Chunk>> pending = new HashMap<>();
    private String lastNotice = "";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        scan();
        var messenger = getServer().getMessenger();
        for (String channel : new String[] {TEXT, MANIFEST, ASSET}) messenger.registerOutgoingPluginChannel(this, channel);
        messenger.registerIncomingPluginChannel(this, REQUEST, this);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().runTaskTimer(this, this::sendPending, 1L, 1L);
        // El mantenimiento empieza y termina solo.
        getServer().getScheduler().runTaskTimer(this, () -> {
            if (!notice().equals(lastNotice)) broadcastText();
        }, 100L, 100L);
    }

    /** imagenes/fondos/{bienvenida,login,registro,carga}.png */
    private void scan() {
        backgrounds.clear();
        images.clear();
        pending.clear();
        File folder = new File(getDataFolder(), "imagenes/fondos");
        if (!folder.isDirectory() && !folder.mkdirs()) return;
        for (String name : BACKGROUNDS) {
            File file = new File(folder, name + ".png");
            if (!file.isFile()) continue;
            try {
                if (file.length() > MAX_BYTES) {
                    getLogger().warning(file.getName() + " supera 4 MB; no se envía.");
                    continue;
                }
                byte[] bytes = Files.readAllBytes(file.toPath());
                if (!validPng(bytes)) {
                    getLogger().warning(file.getName() + " no es un PNG de hasta 2048 px.");
                    continue;
                }
                String sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
                backgrounds.put(name, sha256);
                images.put(sha256, bytes);
                getLogger().info("Fondo cargado: " + name);
            } catch (IOException | NoSuchAlgorithmException exception) {
                getLogger().warning("No se pudo leer " + file.getName() + ": " + exception.getMessage());
            }
        }
    }

    private static boolean validPng(byte[] bytes) {
        if (bytes.length < 24 || ByteBuffer.wrap(bytes).getLong() != 0x89504E470D0A1A0AL) return false;
        int width = ByteBuffer.wrap(bytes, 16, 4).getInt();
        int height = ByteBuffer.wrap(bytes, 20, 4).getInt();
        return width > 0 && width <= 2048 && height > 0 && height <= 2048;
    }

    private String notice() {
        LocalDateTime start = date("mantenimiento.inicio");
        LocalDateTime end = date("mantenimiento.fin");
        LocalDateTime now = LocalDateTime.now();
        if (start != null && end != null && !now.isBefore(start) && now.isBefore(end)) {
            return getConfig().getString("mantenimiento.mensaje", "Mantenimiento programado");
        }
        return getConfig().getString("aviso", "");
    }

    private LocalDateTime date(String path) {
        String value = getConfig().getString(path, "");
        if (value.isBlank()) return null;
        try {
            return LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private void broadcastText() {
        String notice = notice();
        boolean changed = !notice.equals(lastNotice);
        lastNotice = notice;
        for (Player player : Bukkit.getOnlinePlayers()) {
            sendText(player);
            if (changed && !notice.isBlank()) player.sendMessage("[Aviso] " + notice);
        }
    }

    private void sendText(Player player) {
        if (!player.getListeningPluginChannels().contains(TEXT)) return;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeString(out, limit(getConfig().getString("bienvenida", "")));
        writeString(out, limit(notice()));
        player.sendPluginMessage(this, TEXT, out.toByteArray());
    }

    private void sendManifest(Player player) {
        if (!player.getListeningPluginChannels().contains(MANIFEST)) return;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeVarInt(out, backgrounds.size());
        backgrounds.forEach((name, sha256) -> {
            writeString(out, name);
            writeString(out, sha256);
        });
        player.sendPluginMessage(this, MANIFEST, out.toByteArray());
    }

    @EventHandler
    public void onChannel(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(TEXT)) sendText(event.getPlayer());
        if (event.getChannel().equals(MANIFEST)) sendManifest(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        // Una cadena de 64 caracteres hexadecimales: longitud (1 byte) + texto.
        if (!channel.equals(REQUEST) || message.length != 65 || message[0] != 64) return;
        String sha256 = new String(message, 1, 64, StandardCharsets.US_ASCII);
        byte[] bytes = images.get(sha256);
        if (bytes == null) return;
        Queue<Chunk> queue = pending.computeIfAbsent(player.getUniqueId(), id -> new ArrayDeque<>());
        if (queue.stream().anyMatch(chunk -> chunk.sha256().equals(sha256))) return;
        int total = (bytes.length + CHUNK - 1) / CHUNK;
        for (int i = 0; i < total; i++) queue.add(new Chunk(sha256, i, total));
    }

    private void sendPending() {
        pending.forEach((id, queue) -> {
            Player player = Bukkit.getPlayer(id);
            if (player == null) return;
            for (int i = 0; i < CHUNKS_PER_TICK && !queue.isEmpty(); i++) {
                Chunk chunk = queue.poll();
                byte[] bytes = images.get(chunk.sha256());
                int start = chunk.index() * CHUNK;
                int length = Math.min(CHUNK, bytes.length - start);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                writeString(out, chunk.sha256());
                writeVarInt(out, chunk.index());
                writeVarInt(out, chunk.total());
                writeVarInt(out, length);
                out.write(bytes, start, length);
                player.sendPluginMessage(this, ASSET, out.toByteArray());
            }
        });
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            scan();
            Bukkit.getOnlinePlayers().forEach(this::sendManifest);
            broadcastText();
            sender.sendMessage("Interfaz recargada: " + backgrounds.size() + " fondos.");
        } else if (args.length >= 2 && args[0].equalsIgnoreCase("aviso")) {
            String text = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
            getConfig().set("aviso", text.equalsIgnoreCase("off") ? "" : text);
            saveConfig();
            broadcastText();
            sender.sendMessage(text.equalsIgnoreCase("off") ? "Aviso quitado." : "Aviso publicado.");
        } else {
            sender.sendMessage("Uso: /aethinterfaz <reload|aviso texto|aviso off>");
        }
        return true;
    }

    private static String limit(String text) {
        return text.length() > 200 ? text.substring(0, 200) : text;
    }

    private static void writeString(ByteArrayOutputStream out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, bytes.length);
        out.writeBytes(bytes);
    }

    private static void writeVarInt(ByteArrayOutputStream out, int value) {
        while ((value & ~0x7F) != 0) {
            out.write((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.write(value);
    }
}
