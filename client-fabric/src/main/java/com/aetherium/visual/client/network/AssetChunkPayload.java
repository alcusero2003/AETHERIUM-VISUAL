package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Trozo de una imagen enviada por AETHERIUM CONTROL. */
public record AssetChunkPayload(String sha256, int index, int total, byte[] data) implements CustomPayload {
    public static final Id<AssetChunkPayload> ID = new Id<>(Identifier.of("aetherium", "asset"));

    public static final PacketCodec<RegistryByteBuf, AssetChunkPayload> CODEC = PacketCodec.of(
            (payload, buffer) -> {
                buffer.writeString(payload.sha256());
                buffer.writeVarInt(payload.index());
                buffer.writeVarInt(payload.total());
                buffer.writeByteArray(payload.data());
            },
            buffer -> new AssetChunkPayload(buffer.readString(64), buffer.readVarInt(),
                    buffer.readVarInt(), buffer.readByteArray(30000)));

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
