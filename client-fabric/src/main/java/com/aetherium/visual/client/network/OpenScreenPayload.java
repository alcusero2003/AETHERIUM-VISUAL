package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** El servidor pide abrir una de sus interfaces (/aetheriumcontrol abrir). */
public record OpenScreenPayload(String screen) implements CustomPacketPayload {
    public static final Type<OpenScreenPayload> ID =
            new Type<>(Identifier.fromNamespaceAndPath("aetherium", "open_screen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenScreenPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> buffer.writeUtf(payload.screen, 64),
            buffer -> new OpenScreenPayload(buffer.readUtf(64)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
