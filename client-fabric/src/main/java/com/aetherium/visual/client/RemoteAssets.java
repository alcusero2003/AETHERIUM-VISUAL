package com.aetherium.visual.client;

import com.aetherium.visual.client.network.AssetChunkPayload;
import com.aetherium.visual.client.network.AssetRequestPayload;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/** Fondos y marcos enviados por el servidor: caché por SHA-256 y registro como texturas. */
public final class RemoteAssets {
    private static final int MAX_ASSETS = 64;
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_SIDE = 2048;
    private static final int MAX_CHUNKS = 128;

    /** layout: ver FrameHud; solo se usa en marcos. */
    public record Asset(String id, String kind, String name, String sha256, float[] layout,
                        Identifier texture, int width, int height) {}

    private record Declared(String id, String kind, String name, String sha256, float[] layout) {}

    private static final Map<String, Declared> declared = new HashMap<>();
    private static final Map<String, Asset> loaded = new HashMap<>();
    private static final Map<String, byte[][]> partial = new HashMap<>();
    private static final List<String> order = new ArrayList<>();

    private RemoteAssets() {}

    /** Imágenes ya disponibles de un tipo ("fondo", "marco" o "flecha"), en el orden del manifiesto. */
    public static List<Asset> list(String kind) {
        List<Asset> result = new ArrayList<>();
        for (String id : order) {
            Asset asset = loaded.get(id);
            if (asset != null && asset.kind().equals(kind)) result.add(asset);
        }
        return result;
    }

    public static Asset find(String id) {
        return loaded.get(id);
    }

    static void apply(JsonArray assets) {
        clear();
        if (assets == null) return;
        for (JsonElement element : assets) {
            if (order.size() >= MAX_ASSETS) break;
            JsonObject json = element.getAsJsonObject();
            String sha256 = json.get("sha256").getAsString();
            if (!sha256.matches("[0-9a-f]{64}")) continue;
            float[] layout = null;
            int layoutSize = "flecha".equals(json.get("kind").getAsString()) ? 2 : 7;
            if (json.has("layout") && json.getAsJsonArray("layout").size() == layoutSize) {
                layout = new float[layoutSize];
                for (int i = 0; i < layoutSize; i++) layout[i] = json.getAsJsonArray("layout").get(i).getAsFloat();
            }
            Declared entry = new Declared(json.get("id").getAsString(), json.get("kind").getAsString(),
                    json.get("name").getAsString(), sha256, layout);
            declared.put(entry.id(), entry);
            order.add(entry.id());

            byte[] cached = readCache(sha256);
            if (cached != null) register(entry, cached);
            else if (ClientPlayNetworking.canSend(AssetRequestPayload.ID)) {
                ClientPlayNetworking.send(new AssetRequestPayload(sha256));
            }
        }
    }

    static void receive(AssetChunkPayload chunk) {
        boolean expected = declared.values().stream().anyMatch(entry -> entry.sha256().equals(chunk.sha256()));
        if (!expected || chunk.total() < 1 || chunk.total() > MAX_CHUNKS
                || chunk.index() < 0 || chunk.index() >= chunk.total()) return;
        byte[][] parts = partial.computeIfAbsent(chunk.sha256(), key -> new byte[chunk.total()][]);
        if (parts.length != chunk.total()) return;
        parts[chunk.index()] = chunk.data();

        int size = 0;
        for (byte[] part : parts) {
            if (part == null) return;
            size += part.length;
        }
        partial.remove(chunk.sha256());
        if (size > MAX_BYTES) return;
        byte[] bytes = new byte[size];
        int offset = 0;
        for (byte[] part : parts) {
            System.arraycopy(part, 0, bytes, offset, part.length);
            offset += part.length;
        }
        if (!chunk.sha256().equals(hash(bytes))) return;
        try {
            Files.createDirectories(cacheDirectory());
            Files.write(cacheDirectory().resolve(chunk.sha256() + ".png"), bytes);
        } catch (IOException exception) {
            System.err.println("[AETHERIUM Visual] No se pudo guardar en caché: " + exception.getMessage());
        }
        for (Declared entry : declared.values()) {
            if (entry.sha256().equals(chunk.sha256())) register(entry, bytes);
        }
    }

    /** Al salir del servidor, sus imágenes dejan de estar disponibles (la caché permanece). */
    static void clear() {
        for (Asset asset : loaded.values()) {
            Minecraft.getInstance().getTextureManager().release(asset.texture());
        }
        loaded.clear();
        declared.clear();
        partial.clear();
        order.clear();
    }

    private static void register(Declared entry, byte[] bytes) {
        try {
            NativeImage image = NativeImage.read(bytes);
            if (image.getWidth() > MAX_SIDE || image.getHeight() > MAX_SIDE) {
                image.close();
                return;
            }
            // Capturamos dimensiones antes de transferir la imagen al proveedor GPU.
            int imageWidth = image.getWidth();
            int imageHeight = image.getHeight();
            // Un identificador por entrada: dos entradas pueden compartir el mismo archivo.
            Identifier texture = Identifier.fromNamespaceAndPath("aetherium",
                    "remote/" + entry.sha256() + "_" + order.indexOf(entry.id()));
            TextureResources resources = TextureResources.from2dImage(texture::toString, image);
            Minecraft.getInstance().getTextureManager()
                    .registerProvider(texture, new ExternalTextureProvider(resources));
            loaded.put(entry.id(), new Asset(entry.id(), entry.kind(), entry.name(), entry.sha256(),
                    entry.layout(), texture, imageWidth, imageHeight));
        } catch (IOException exception) {
            System.err.println("[AETHERIUM Visual] Imagen no válida " + entry.name() + ": " + exception.getMessage());
        }
    }

    private static Path cacheDirectory() {
        return FabricLoader.getInstance().getConfigDir().resolve("aetherium_visuals_cache");
    }

    private static byte[] readCache(String sha256) {
        Path file = cacheDirectory().resolve(sha256 + ".png");
        try {
            if (!Files.exists(file) || Files.size(file) > MAX_BYTES) return null;
            byte[] bytes = Files.readAllBytes(file);
            return sha256.equals(hash(bytes)) ? bytes : null;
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
