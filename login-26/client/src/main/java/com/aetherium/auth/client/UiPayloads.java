package com.aetherium.auth.client;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;

/** Mensajes con el plugin AETHERIUM-Interfaz. */
final class UiPayloads {
    private UiPayloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("aetherium", path));
    }

    record Text(String welcome, String notice) implements CustomPacketPayload {
        static final Type<Text> TYPE = UiPayloads.type("ui");
        static final StreamCodec<FriendlyByteBuf, Text> CODEC = CustomPacketPayload.codec(
                (value, buf) -> {
                    buf.writeUtf(value.welcome, 200);
                    buf.writeUtf(value.notice, 200);
                },
                buf -> new Text(buf.readUtf(200), buf.readUtf(200)));

        @Override public Type<Text> type() { return TYPE; }
    }

    /** Fondos disponibles: nombre → SHA-256. */
    record Manifest(Map<String, String> backgrounds) implements CustomPacketPayload {
        static final Type<Manifest> TYPE = UiPayloads.type("ui_manifest");
        static final StreamCodec<FriendlyByteBuf, Manifest> CODEC = CustomPacketPayload.codec(
                (value, buf) -> {
                    buf.writeVarInt(value.backgrounds.size());
                    value.backgrounds.forEach((name, hash) -> {
                        buf.writeUtf(name, 32);
                        buf.writeUtf(hash, 64);
                    });
                },
                buf -> {
                    Map<String, String> result = new LinkedHashMap<>();
                    for (int i = Math.min(buf.readVarInt(), 8); i > 0; i--) result.put(buf.readUtf(32), buf.readUtf(64));
                    return new Manifest(result);
                });

        @Override public Type<Manifest> type() { return TYPE; }
    }

    record Request(String hash) implements CustomPacketPayload {
        static final Type<Request> TYPE = UiPayloads.type("ui_asset_request");
        static final StreamCodec<FriendlyByteBuf, Request> CODEC = CustomPacketPayload.codec(
                (value, buf) -> buf.writeUtf(value.hash, 64), buf -> new Request(buf.readUtf(64)));

        @Override public Type<Request> type() { return TYPE; }
    }

    record Chunk(String hash, int index, int total, byte[] data) implements CustomPacketPayload {
        static final Type<Chunk> TYPE = UiPayloads.type("ui_asset");
        static final StreamCodec<FriendlyByteBuf, Chunk> CODEC = CustomPacketPayload.codec(
                (value, buf) -> {
                    buf.writeUtf(value.hash, 64);
                    buf.writeVarInt(value.index);
                    buf.writeVarInt(value.total);
                    buf.writeByteArray(value.data);
                },
                buf -> new Chunk(buf.readUtf(64), buf.readVarInt(), buf.readVarInt(), buf.readByteArray(30000)));

        @Override public Type<Chunk> type() { return TYPE; }
    }
}
