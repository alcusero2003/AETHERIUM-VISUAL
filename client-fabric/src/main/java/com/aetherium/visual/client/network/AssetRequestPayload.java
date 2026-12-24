package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Pide al servidor una imagen que no está en caché. */
public record AssetRequestPayload(String sha256) implements CustomPayload {
    public static final Id<AssetRequestPayload> ID = new Id<>(Identifier.of("aetherium", "asset_request"));

    public static final PacketCodec<RegistryByteBuf, AssetRequestPayload> CODEC = PacketCodec.of(
            (payload, buffer) -> buffer.writeString(payload.sha256()),
            buffer -> new AssetRequestPayload(buffer.readString(64)));

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
