package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Señal de /aetheriummenu (AETHERIUM-WORLDS). */
public record OpenMenuPayload() implements CustomPayload {
    public static final Id<OpenMenuPayload> ID = new Id<>(Identifier.of("aetherium", "open_menu"));

    public static final PacketCodec<RegistryByteBuf, OpenMenuPayload> CODEC = PacketCodec.of(
            (payload, buffer) -> buffer.writeByte(1),
            buffer -> {
                buffer.skipBytes(buffer.readableBytes());
                return new OpenMenuPayload();
            });

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
