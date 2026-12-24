package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Raw profile bytes sent by AETHERIUM-CHARACTERS (DataOutputStream protocol v1). */
public record PlayerProfilePayload(byte[] data) implements CustomPayload {
    public static final Id<PlayerProfilePayload> ID =
            new Id<>(Identifier.of("aetherium", "player_profile"));

    public static final PacketCodec<RegistryByteBuf, PlayerProfilePayload> CODEC = PacketCodec.of(
            (payload, buffer) -> buffer.writeBytes(payload.data()),
            buffer -> {
                byte[] data = new byte[buffer.readableBytes()];
                buffer.readBytes(data);
                return new PlayerProfilePayload(data);
            }
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
