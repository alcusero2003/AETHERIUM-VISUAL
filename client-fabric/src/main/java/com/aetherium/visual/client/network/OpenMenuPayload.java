package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Señal de /aetheriummenu (AETHERIUM-WORLDS). */
public record OpenMenuPayload() implements CustomPacketPayload {
    public static final Type<OpenMenuPayload> ID = new Type<>(Identifier.fromNamespaceAndPath("aetherium", "open_menu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMenuPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> buffer.writeByte(1),
            buffer -> {
                buffer.skipBytes(buffer.readableBytes());
                return new OpenMenuPayload();
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
