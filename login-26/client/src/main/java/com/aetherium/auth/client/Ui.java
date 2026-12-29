package com.aetherium.auth.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

/** Contenido enviado por el servidor. Sin él se usan las imágenes del mod. */
final class Ui {
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private static final int MAX_CHUNKS = 200;
    /** Nombre de la imagen del mod → nombre del archivo en el servidor. */
    private static final Map<String, String> SERVER_NAMES =
            Map.of("welcome", "bienvenida", "login", "login", "register", "registro", "loading", "carga");

    private static final Map<String, String> wanted = new HashMap<>();
    private static final Map<String, Identifier> textures = new HashMap<>();
    private static final Map<String, byte[][]> partial = new HashMap<>();
    /** Texturas creadas aquí: hay que cerrarlas al soltarlas. */
    private static final Map<String, TextureResources> resources = new HashMap<>();
    static String welcome = "";
    static String notice = "";

    private Ui() {}

    static void init() {
        PayloadTypeRegistry.clientboundPlay().register(UiPayloads.Text.TYPE, UiPayloads.Text.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(UiPayloads.Manifest.TYPE, UiPayloads.Manifest.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(UiPayloads.Chunk.TYPE, UiPayloads.Chunk.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(UiPayloads.Request.TYPE, UiPayloads.Request.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(UiPayloads.Text.TYPE, (text, context) -> {
            welcome = text.welcome();
            notice = text.notice();
        });
        ClientPlayNetworking.registerGlobalReceiver(UiPayloads.Manifest.TYPE, (manifest, context) -> apply(manifest.backgrounds()));
        ClientPlayNetworking.registerGlobalReceiver(UiPayloads.Chunk.TYPE, (chunk, context) -> receive(chunk));
    }

    static Identifier background(String image) {
        Identifier remote = textures.get(SERVER_NAMES.get(image));
        return remote != null ? remote
                : Identifier.fromNamespaceAndPath("aetherium_auth", "textures/" + image + ".png");
    }

    static void clear() {
        releaseTextures();
        wanted.clear();
        partial.clear();
        welcome = "";
        notice = "";
    }

    private static void releaseTextures() {
        textures.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        textures.clear();
        resources.values().forEach(TextureResources::close);
        resources.clear();
    }

    private static void apply(Map<String, String> backgrounds) {
        releaseTextures();
        wanted.clear();
        partial.clear();
        backgrounds.forEach((name, hash) -> {
            if (!SERVER_NAMES.containsValue(name) || !hash.matches("[0-9a-f]{64}")) return;
            wanted.put(name, hash);
            byte[] cached = readCache(hash);
            if (cached != null) register(name, cached);
            else if (ClientPlayNetworking.canSend(UiPayloads.Request.TYPE)) {
                ClientPlayNetworking.send(new UiPayloads.Request(hash));
            }
        });
    }

    private static void receive(UiPayloads.Chunk chunk) {
        if (!wanted.containsValue(chunk.hash()) || chunk.total() < 1 || chunk.total() > MAX_CHUNKS
                || chunk.index() < 0 || chunk.index() >= chunk.total()) return;
        byte[][] parts = partial.computeIfAbsent(chunk.hash(), key -> new byte[chunk.total()][]);
        if (parts.length != chunk.total()) return;
        parts[chunk.index()] = chunk.data();
        int size = 0;
        for (byte[] part : parts) {
            if (part == null) return;
            size += part.length;
        }
        partial.remove(chunk.hash());
        if (size > MAX_BYTES) return;
        byte[] bytes = new byte[size];
        int offset = 0;
        for (byte[] part : parts) {
            System.arraycopy(part, 0, bytes, offset, part.length);
            offset += part.length;
        }
        if (!chunk.hash().equals(hash(bytes))) return;
        try {
            Files.createDirectories(cache());
            Files.write(cache().resolve(chunk.hash() + ".png"), bytes);
        } catch (IOException exception) {
            System.err.println("[AETHERIUM Login] No se pudo guardar la imagen: " + exception.getMessage());
        }
        wanted.forEach((name, hash) -> {
            if (hash.equals(chunk.hash())) register(name, bytes);
        });
    }

    private static void register(String name, byte[] bytes) {
        try {
            try (NativeImage image = NativeImage.read(bytes)) {
                if (image.getWidth() > 2048 || image.getHeight() > 2048) return;
                Identifier id = Identifier.fromNamespaceAndPath("aetherium_auth", "remote/" + name);
                TextureResources texture = TextureResources.from2dImage(() -> "aetherium " + name, image,
                        RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                                FilterMode.LINEAR, FilterMode.LINEAR, false));
                Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
                TextureResources previous = resources.put(name, texture);
                if (previous != null) previous.close();
                textures.put(name, id);
            }
        } catch (IOException exception) {
            System.err.println("[AETHERIUM Login] Imagen no válida: " + exception.getMessage());
        }
    }

    private static Path cache() {
        return FabricLoader.getInstance().getConfigDir().resolve("aetherium_login_cache");
    }

    private static byte[] readCache(String hash) {
        Path file = cache().resolve(hash + ".png");
        try {
            if (!Files.exists(file) || Files.size(file) > MAX_BYTES) return null;
            byte[] bytes = Files.readAllBytes(file);
            return hash.equals(hash(bytes)) ? bytes : null;
        } catch (IOException exception) {
            return null;
        }
    }

    private static String hash(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
