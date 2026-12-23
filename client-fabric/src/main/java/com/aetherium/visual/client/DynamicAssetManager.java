package com.aetherium.visual.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class DynamicAssetManager {
    private static final int MAX_ASSET_BYTES = 2 * 1024 * 1024;
    private static final int MAX_ASSETS = 64;
    private static final int MAX_DIMENSION = 2048;
    private static final Map<String, TextureRef> TEXTURES = new ConcurrentHashMap<>();
    private static final Map<String, String> ACTIVE_HASHES = new ConcurrentHashMap<>();
    private static final Set<String> REQUESTED_HASHES = ConcurrentHashMap.newKeySet();

    private DynamicAssetManager() {}

    public static void sync(JsonArray assets) {
        if (assets == null) return;
        if (assets.size() > MAX_ASSETS) {
            DynamicUiConfig.setAssetStatus("Demasiadas imágenes en el manifiesto");
            return;
        }
        for (JsonElement element : assets) {
            try {
                JsonObject object = element.getAsJsonObject();
                String id = object.get("id").getAsString();
                String type = object.get("type").getAsString();
                String url = object.get("url").getAsString();
                String sha256 = object.get("sha256").getAsString().toLowerCase();
                long size = object.get("size").getAsLong();
                if (!validId(id) || !(type.equals("image/png") || type.equals("image/jpeg"))
                        || !sha256.matches("[0-9a-f]{64}") || size < 1 || size > MAX_ASSET_BYTES) {
                    DynamicUiConfig.setAssetStatus("Imagen rechazada: metadatos no válidos");
                    continue;
                }
                URI uri = URI.create(url);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
                    DynamicUiConfig.setAssetStatus("Imagen rechazada: se requiere una URL HTTPS segura");
                    continue;
                }
                if (sha256.equals(ACTIVE_HASHES.get(id))) continue;
                String requestKey = id + "|" + sha256;
                if (!REQUESTED_HASHES.add(requestKey)) continue;
                Asset asset = new Asset(id, type, url, sha256, size);
                CompletableFuture.runAsync(() -> downloadAndInstall(asset, requestKey));
            } catch (Exception exception) {
                DynamicUiConfig.setAssetStatus("No se pudo leer una imagen del manifiesto");
            }
        }
    }

    private static boolean validId(String id) {
        return id != null && id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
    }

    private static void downloadAndInstall(Asset asset, String requestKey) {
        try {
            String extension = asset.type().equals("image/png") ? ".png" : ".jpg";
            var cacheDirectory = FabricLoader.getInstance().getConfigDir()
                    .resolve("aetherium_visuals").resolve("dynamic-assets");
            java.nio.file.Files.createDirectories(cacheDirectory);
            var cacheFile = cacheDirectory.resolve(asset.sha256() + extension);
            byte[] bytes = null;
            if (java.nio.file.Files.isRegularFile(cacheFile)
                    && java.nio.file.Files.size(cacheFile) == asset.size()) {
                byte[] cached = java.nio.file.Files.readAllBytes(cacheFile);
                if (sha256(cached).equals(asset.sha256())) bytes = cached;
            }
            if (bytes == null) {
                HttpURLConnection connection = (HttpURLConnection) URI.create(asset.url()).toURL().openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(12000);
                connection.setInstanceFollowRedirects(true);
                connection.setRequestProperty("User-Agent", "AETHERIUM-VISUAL/0.2.4");
                try {
                    connection.connect();
                    if (!"https".equalsIgnoreCase(connection.getURL().getProtocol())
                            || connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                        throw new IllegalStateException("Respuesta HTTPS no válida");
                    }
                    long contentLength = connection.getContentLengthLong();
                    if (contentLength > MAX_ASSET_BYTES || (contentLength >= 0 && contentLength != asset.size())) {
                        throw new IllegalStateException("Tamaño de imagen no válido");
                    }
                    try (InputStream input = connection.getInputStream()) {
                        bytes = readBounded(input, MAX_ASSET_BYTES);
                    }
                } finally {
                    connection.disconnect();
                }
                if (bytes.length != asset.size() || !sha256(bytes).equals(asset.sha256())) {
                    throw new IllegalStateException("El tamaño o SHA-256 de la imagen no coincide");
                }
                java.nio.file.Files.write(cacheFile, bytes);
            }

            NativeImage image = NativeImage.read(new ByteArrayInputStream(bytes));
            int imageWidth = image.getWidth();
            int imageHeight = image.getHeight();
            if (imageWidth < 1 || imageHeight < 1 || imageWidth > MAX_DIMENSION || imageHeight > MAX_DIMENSION) {
                image.close();
                throw new IllegalStateException("Dimensiones de imagen no permitidas");
            }
            NativeImage finalImage = image;
            MinecraftClient.getInstance().execute(() -> {
                try {
                    NativeImageBackedTexture texture = new NativeImageBackedTexture(
                            () -> "AETHERIUM CONTROL asset " + asset.id(), finalImage);
                    Identifier textureId = MinecraftClient.getInstance().getTextureManager()
                            .registerDynamicTexture("aetherium_control_" + asset.sha256().substring(0, 20), texture);
                    TEXTURES.put(asset.id(), new TextureRef(textureId, imageWidth, imageHeight));
                    ACTIVE_HASHES.put(asset.id(), asset.sha256());
                    DynamicUiConfig.setAssetStatus("Imágenes dinámicas listas");
                } catch (Exception exception) {
                    finalImage.close();
                    DynamicUiConfig.setAssetStatus("No se pudo registrar una imagen dinámica");
                } finally {
                    REQUESTED_HASHES.remove(requestKey);
                }
            });
        } catch (Exception exception) {
            REQUESTED_HASHES.remove(asset.sha256());
            DynamicUiConfig.setAssetStatus("Error al descargar una imagen: " + exception.getMessage());
        }
    }

    private static byte[] readBounded(InputStream input, int maxBytes) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > maxBytes) throw new IllegalStateException("La imagen supera el límite permitido");
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    public static TextureRef texture(String assetId) {
        if (assetId == null || assetId.isBlank()) return null;
        return TEXTURES.get(assetId);
    }

    private record Asset(String id, String type, String url, String sha256, long size) {}
    public record TextureRef(Identifier identifier, int width, int height) {}
}
