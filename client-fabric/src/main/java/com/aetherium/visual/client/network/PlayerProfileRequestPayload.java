package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Empty client request for a fresh profile snapshot from AETHERIUM-CHARACTERS. */
public record PlayerProfileRequestPayload() implements CustomPayload {
    public static final Id<PlayerProfileRequestPayload> ID =
            new Id<>(Identifier.of("aetherium", "player_profile_request"));

    public static final PacketCodec<RegistryByteBuf, PlayerProfileRequestPayload> CODEC = PacketCodec.of(
            (payload, buffer) -> { },
            buffer -> new PlayerProfileRequestPayload()
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
