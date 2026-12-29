package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Trozo de una imagen enviada por AETHERIUM CONTROL. */
public record AssetChunkPayload(String sha256, int index, int total, byte[] data) implements CustomPacketPayload {
    public static final Type<AssetChunkPayload> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("aetherium", "asset"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AssetChunkPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> {
                buffer.writeUtf(payload.sha256());
                buffer.writeVarInt(payload.index());
                buffer.writeVarInt(payload.total());
                buffer.writeByteArray(payload.data());
            },
            buffer -> new AssetChunkPayload(buffer.readUtf(64), buffer.readVarInt(),
                    buffer.readVarInt(), buffer.readByteArray(30000)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
