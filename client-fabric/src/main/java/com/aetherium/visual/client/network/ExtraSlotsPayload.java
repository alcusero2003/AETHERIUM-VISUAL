package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Contenido de las ranuras de anillo, capa y gemas. Cada objeto va en NBT comprimido; vacío = sin objeto. */
public record ExtraSlotsPayload(List<byte[]> items) implements CustomPacketPayload {
    public static final Type<ExtraSlotsPayload> ID =
            new Type<>(Identifier.fromNamespaceAndPath("aetherium", "extra_slots"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ExtraSlotsPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> {
                buffer.writeByte(payload.items.size());
                payload.items.forEach(buffer::writeByteArray);
            },
            buffer -> {
                int count = Math.min(16, buffer.readByte());
                List<byte[]> items = new ArrayList<>();
                for (int i = 0; i < count; i++) items.add(buffer.readByteArray(32_768));
                return new ExtraSlotsPayload(items);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
