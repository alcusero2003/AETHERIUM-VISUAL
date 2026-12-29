package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Pide al servidor una imagen que no está en caché. */
public record AssetRequestPayload(String sha256) implements CustomPacketPayload {
    public static final Type<AssetRequestPayload> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("aetherium", "asset_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AssetRequestPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> buffer.writeUtf(payload.sha256()),
            buffer -> new AssetRequestPayload(buffer.readUtf(64)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
