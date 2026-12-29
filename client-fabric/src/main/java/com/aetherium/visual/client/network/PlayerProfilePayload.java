package com.aetherium.visual.client.network;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Perfil que envía AETHERIUM-CHARACTERS (v1 legacy y v2 con raza/clase/saldo AC). */
public record PlayerProfilePayload(String race, String playerClass, String rank, String pactType, String pactName,
                                   String faction, String guild, boolean economyAvailable,
                                   long balanceAc, List<String> titles) implements CustomPacketPayload {
    public static final Type<PlayerProfilePayload> ID =
            new Type<>(ResourceLocation.fromNamespaceAndPath("aetherium", "player_profile"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerProfilePayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> {
                throw new UnsupportedOperationException("El cliente solo recibe el perfil");
            },
            PlayerProfilePayload::read);

    private static PlayerProfilePayload read(RegistryFriendlyByteBuf buffer) {
        int version = buffer.readUnsignedByte();
        if (version == 1) {
            String pactType = text(buffer);
            String pactName = text(buffer);
            String rank = text(buffer);
            String faction = text(buffer);
            String guild = text(buffer);
            buffer.readDouble(); // dinero manual antiguo: nunca se muestra como saldo AC real
            List<String> titles = readTitles(buffer);
            return new PlayerProfilePayload("", "", rank, pactType, pactName, faction, guild,
                    false, 0L, titles);
        }
        if (version == 2) {
            String race = text(buffer);
            String playerClass = text(buffer);
            String pactType = text(buffer);
            String pactName = text(buffer);
            String rank = text(buffer);
            String faction = text(buffer);
            String guild = text(buffer);
            boolean economyAvailable = buffer.readBoolean();
            long balanceAc = buffer.readLong();
            List<String> titles = readTitles(buffer);
            return new PlayerProfilePayload(race, playerClass, rank, pactType, pactName, faction, guild,
                    economyAvailable, balanceAc, titles);
        }
        buffer.skipBytes(buffer.readableBytes());
        return empty();
    }

    private static List<String> readTitles(RegistryFriendlyByteBuf buffer) {
        int count = buffer.readUnsignedByte();
        if (count > 12) throw new IllegalArgumentException("Demasiados títulos en el perfil");
        List<String> titles = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            text(buffer); // categoría
            titles.add(text(buffer));
        }
        return List.copyOf(titles);
    }

    private static String text(RegistryFriendlyByteBuf buffer) {
        byte[] data = new byte[buffer.readUnsignedShort()];
        buffer.readBytes(data);
        return new String(data, StandardCharsets.UTF_8);
    }

    private static PlayerProfilePayload empty() {
        return new PlayerProfilePayload("", "", "", "", "", "", "", false, 0L, List.of());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
