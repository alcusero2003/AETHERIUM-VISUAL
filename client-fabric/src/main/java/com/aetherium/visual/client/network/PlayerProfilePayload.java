package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Perfil que envía AETHERIUM-CHARACTERS (protocolo 1, formato DataOutputStream). */
public record PlayerProfilePayload(String pactType, String pactName, String faction, String guild,
                                   List<String> titles) implements CustomPayload {
    public static final Id<PlayerProfilePayload> ID = new Id<>(Identifier.of("aetherium", "player_profile"));

    public static final PacketCodec<RegistryByteBuf, PlayerProfilePayload> CODEC = PacketCodec.of(
            (payload, buffer) -> {
                throw new UnsupportedOperationException("El cliente solo recibe el perfil");
            },
            PlayerProfilePayload::read);

    private static PlayerProfilePayload read(RegistryByteBuf buffer) {
        if (buffer.readByte() != 1) {
            buffer.skipBytes(buffer.readableBytes());
            return new PlayerProfilePayload("", "", "", "", List.of());
        }
        String pactType = text(buffer);
        String pactName = text(buffer);
        text(buffer); // rango libre: se usa el rango de aventurero del manifiesto
        String faction = text(buffer);
        String guild = text(buffer);
        buffer.readDouble(); // dinero manual de CHARACTERS: no es el saldo de Economy
        int count = buffer.readByte();
        List<String> titles = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            text(buffer);
            titles.add(text(buffer));
        }
        return new PlayerProfilePayload(pactType, pactName, faction, guild, List.copyOf(titles));
    }

    private static String text(RegistryByteBuf buffer) {
        byte[] data = new byte[buffer.readUnsignedShort()];
        buffer.readBytes(data);
        return new String(data, StandardCharsets.UTF_8);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
