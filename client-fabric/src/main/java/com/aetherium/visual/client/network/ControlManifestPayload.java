package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ControlManifestPayload(String json) implements CustomPacketPayload {
    public static final Type<ControlManifestPayload> ID =
            new Type<>(ResourceLocation.fromNamespaceAndPath("aetherium", "control"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ControlManifestPayload> CODEC =
            StreamCodec.ofMember(
                    (payload, buffer) -> buffer.writeUtf(payload.json()),
                    buffer -> new ControlManifestPayload(buffer.readUtf(32767))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
