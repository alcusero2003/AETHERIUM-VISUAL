package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Avisa al servidor de que se pulsó un botón; solo viaja el ID de la acción. */
public record ActionPayload(String actionId) implements CustomPacketPayload {
    public static final Type<ActionPayload> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("aetherium", "action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> buffer.writeUtf(payload.actionId()),
            buffer -> new ActionPayload(buffer.readUtf(64)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
