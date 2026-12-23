package com.aetherium.visual.client.network;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.util.Identifier;

public record ControlManifestPayload(String json) implements CustomPayload {
    public static final Id<ControlManifestPayload> ID =
            new Id<>(Identifier.of("aetherium", "control"));

    public static final PacketCodec<RegistryByteBuf, ControlManifestPayload> CODEC =
            PacketCodec.of(
                    (payload, buffer) -> buffer.writeString(payload.json()),
                    buffer -> new ControlManifestPayload(buffer.readString(32767))
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
