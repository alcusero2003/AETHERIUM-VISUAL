package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Avisa al servidor de que se pulsó un botón; solo viaja el ID de la acción. */
public record ActionPayload(String actionId) implements CustomPayload {
    public static final Id<ActionPayload> ID = new Id<>(Identifier.of("aetherium", "action"));

    public static final PacketCodec<RegistryByteBuf, ActionPayload> CODEC = PacketCodec.of(
            (payload, buffer) -> buffer.writeString(payload.actionId()),
            buffer -> new ActionPayload(buffer.readString(64)));

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
