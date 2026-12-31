package com.aetherium.visual.client.network;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Protocolo v1 de AETHERIUM-ECONOMY-AC: catálogo general (VanillaShopBridge) y saldo (VisualsEconomyBridge). */
public final class EconomyPayloads {
    private static final int PROTOCOL = 1;
    public static final String SHOP_ID = "aetherium:vanilla";

    private EconomyPayloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("aetherium", path));
    }

    private static void version(RegistryFriendlyByteBuf buffer) {
        int value = buffer.readUnsignedByte();
        if (value != PROTOCOL) throw new IllegalArgumentException("Protocolo de Economy incompatible: " + value);
    }

    /** Texto en el formato de DataOutput.writeUTF, que es el que usa Paper en estos canales. */
    private static void writeUtf(RegistryFriendlyByteBuf buffer, String value) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            new DataOutputStream(bytes).writeUTF(value);
            buffer.writeBytes(bytes.toByteArray());
        } catch (IOException exception) {
            throw new IllegalArgumentException("Texto inválido", exception);
        }
    }

    private static String readUtf(RegistryFriendlyByteBuf buffer) {
        int length = buffer.readUnsignedShort();
        if (length > 4096) throw new IllegalArgumentException("Texto demasiado largo");
        byte[] encoded = new byte[length + 2];
        encoded[0] = (byte) (length >>> 8);
        encoded[1] = (byte) length;
        buffer.readBytes(encoded, 2, length);
        try {
            return new DataInputStream(new ByteArrayInputStream(encoded)).readUTF();
        } catch (IOException exception) {
            throw new IllegalArgumentException("Texto inválido", exception);
        }
    }

    public record Offer(String material, long stock, long price) {}

    /** Un lote del catálogo (hasta 54 artículos). Economy manda varios seguidos. */
    public record Catalog(String shop, String name, List<Offer> offers) implements CustomPacketPayload {
        public static final Type<Catalog> ID = EconomyPayloads.id("market_catalog");
        public static final StreamCodec<RegistryFriendlyByteBuf, Catalog> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo se recibe"); },
                buffer -> {
                    version(buffer);
                    String shop = readUtf(buffer);
                    String name = readUtf(buffer);
                    int count = buffer.readUnsignedByte();
                    List<Offer> offers = new ArrayList<>(count);
                    for (int i = 0; i < count; i++)
                        offers.add(new Offer(readUtf(buffer), buffer.readLong(), buffer.readLong()));
                    return new Catalog(shop, name, List.copyOf(offers));
                });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    /** Economy acepta entre 1 y 16 unidades por este canal. */
    public record Buy(String material, long quantity) implements CustomPacketPayload {
        public static final Type<Buy> ID = EconomyPayloads.id("market_buy");
        public static final StreamCodec<RegistryFriendlyByteBuf, Buy> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> {
                    buffer.writeByte(PROTOCOL);
                    writeUtf(buffer, SHOP_ID);
                    writeUtf(buffer, payload.material());
                    buffer.writeLong(payload.quantity());
                },
                buffer -> { throw new UnsupportedOperationException("Solo se envía"); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record BuyResult(boolean success, String message) implements CustomPacketPayload {
        public static final Type<BuyResult> ID = EconomyPayloads.id("market_result");
        public static final StreamCodec<RegistryFriendlyByteBuf, BuyResult> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo se recibe"); },
                buffer -> { version(buffer); return new BuyResult(buffer.readBoolean(), readUtf(buffer)); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record BalanceRequest() implements CustomPacketPayload {
        public static final Type<BalanceRequest> ID = EconomyPayloads.id("ac_balance_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, BalanceRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> buffer.writeByte(PROTOCOL),
                buffer -> { throw new UnsupportedOperationException("Solo se envía"); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Balance(long amount) implements CustomPacketPayload {
        public static final Type<Balance> ID = EconomyPayloads.id("ac_balance");
        public static final StreamCodec<RegistryFriendlyByteBuf, Balance> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo se recibe"); },
                buffer -> { version(buffer); return new Balance(buffer.readLong()); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    /** Mercado de jugadores: lo atiende AETHERIUM-Visual-Control sobre los servicios de Economy. */
    public record PlayersRequest(String query) implements CustomPacketPayload {
        public static final Type<PlayersRequest> ID = EconomyPayloads.id("players_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, PlayersRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> buffer.writeUtf(payload.query(), 64),
                buffer -> { throw new UnsupportedOperationException("Solo se envía"); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record PlayersAction(String order) implements CustomPacketPayload {
        public static final Type<PlayersAction> ID = EconomyPayloads.id("players_action");
        public static final StreamCodec<RegistryFriendlyByteBuf, PlayersAction> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> buffer.writeUtf(payload.order(), 64),
                buffer -> { throw new UnsupportedOperationException("Solo se envía"); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record PlayersData(String json) implements CustomPacketPayload {
        public static final Type<PlayersData> ID = EconomyPayloads.id("players_data");
        public static final StreamCodec<RegistryFriendlyByteBuf, PlayersData> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo se recibe"); },
                buffer -> new PlayersData(buffer.readUtf(262_144)));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }
}
