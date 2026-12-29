package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Solicita a CHARACTERS un snapshot reciente del perfil del jugador. */
public record PlayerProfileRequestPayload() implements CustomPacketPayload {
    public static final Type<PlayerProfileRequestPayload> ID =
            new Type<>(ResourceLocation.fromNamespaceAndPath("aetherium", "player_profile_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerProfileRequestPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> { },
            buffer -> new PlayerProfileRequestPayload()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
