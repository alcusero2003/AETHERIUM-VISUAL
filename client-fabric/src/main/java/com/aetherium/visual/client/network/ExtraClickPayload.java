package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Clic en una ranura extra; -1 solo pide su contenido. El servidor decide qué se mueve. */
public record ExtraClickPayload(int slot) implements CustomPacketPayload {
    public static final Type<ExtraClickPayload> ID =
            new Type<>(Identifier.fromNamespaceAndPath("aetherium", "extra_click"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ExtraClickPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> buffer.writeByte(payload.slot),
            buffer -> new ExtraClickPayload(buffer.readByte()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
