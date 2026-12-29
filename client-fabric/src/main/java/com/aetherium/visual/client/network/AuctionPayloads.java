package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Protocolo binario compatible con AuctionNetworkBridge de AETHERIUM-ECONOMY-AC (v1). */
public final class AuctionPayloads {
    private static final int PROTOCOL = 1;
    private static final String PREFIX = "auction_";

    private AuctionPayloads() {}

    private static <T extends CustomPayload> CustomPayload.Id<T> id(String path) {
        return new CustomPayload.Id<>(Identifier.of("aetherium", PREFIX + path));
    }

    private static void version(RegistryByteBuf buffer) {
        int value = buffer.readUnsignedByte();
        if (value != PROTOCOL) throw new IllegalArgumentException("Protocolo de subastas incompatible: " + value);
    }

    private static void writeUtf(RegistryByteBuf buffer, String value) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeUTF(value == null ? "" : value);
            out.flush();
            buffer.writeBytes(bytes.toByteArray());
        } catch (IOException exception) {
            throw new IllegalArgumentException("Texto de subasta inválido", exception);
        }
    }

    private static String readUtf(RegistryByteBuf buffer) {
        int length = buffer.readUnsignedShort();
        if (length > 4096) throw new IllegalArgumentException("Texto de subasta demasiado largo");
        byte[] encoded = new byte[length + 2];
        encoded[0] = (byte) (length >>> 8);
        encoded[1] = (byte) length;
        buffer.readBytes(encoded, 2, length);
        try {
            return new DataInputStream(new ByteArrayInputStream(encoded)).readUTF();
        } catch (IOException exception) {
            throw new IllegalArgumentException("Texto de subasta inválido", exception);
        }
    }

    public record Auction(String label, long id, int quantity, long startPrice, long currentBid,
                          long minimumBid, long endsAt, boolean seller, boolean highBidder) {}

    public record Claimable(long id, String label, int quantity) {}

    public record BrowseRequest(int page) implements CustomPayload {
        public static final Id<BrowseRequest> ID = id("browse_request");
        public static final PacketCodec<RegistryByteBuf, BrowseRequest> CODEC = PacketCodec.of(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeInt(payload.page()); },
                buffer -> { version(buffer); return new BrowseRequest(buffer.readInt()); });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record MineRequest(int page) implements CustomPayload {
        public static final Id<MineRequest> ID = id("mine_request");
        public static final PacketCodec<RegistryByteBuf, MineRequest> CODEC = PacketCodec.of(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeInt(payload.page()); },
                buffer -> { version(buffer); return new MineRequest(buffer.readInt()); });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record DetailRequest(long auctionId) implements CustomPayload {
        public static final Id<DetailRequest> ID = id("detail_request");
        public static final PacketCodec<RegistryByteBuf, DetailRequest> CODEC = PacketCodec.of(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeLong(payload.auctionId()); },
                buffer -> { version(buffer); return new DetailRequest(buffer.readLong()); });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CreateRequest(long price, int hours, int slot) implements CustomPayload {
        public static final Id<CreateRequest> ID = id("create_request");
        public static final PacketCodec<RegistryByteBuf, CreateRequest> CODEC = PacketCodec.of(
                (payload, buffer) -> {
                    buffer.writeByte(PROTOCOL); buffer.writeLong(payload.price());
                    buffer.writeInt(payload.hours()); buffer.writeInt(payload.slot());
                },
                buffer -> {
                    version(buffer);
                    return new CreateRequest(buffer.readLong(), buffer.readInt(), buffer.readInt());
                });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record BidRequest(long auctionId, long amount) implements CustomPayload {
        public static final Id<BidRequest> ID = id("bid_request");
        public static final PacketCodec<RegistryByteBuf, BidRequest> CODEC = PacketCodec.of(
                (payload, buffer) -> {
                    buffer.writeByte(PROTOCOL); buffer.writeLong(payload.auctionId()); buffer.writeLong(payload.amount());
                },
                buffer -> { version(buffer); return new BidRequest(buffer.readLong(), buffer.readLong()); });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CancelRequest(long auctionId) implements CustomPayload {
        public static final Id<CancelRequest> ID = id("cancel_request");
        public static final PacketCodec<RegistryByteBuf, CancelRequest> CODEC = PacketCodec.of(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeLong(payload.auctionId()); },
                buffer -> { version(buffer); return new CancelRequest(buffer.readLong()); });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record ClaimRequest(long auctionId) implements CustomPayload {
        public static final Id<ClaimRequest> ID = id("claim_request");
        public static final PacketCodec<RegistryByteBuf, ClaimRequest> CODEC = PacketCodec.of(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeLong(payload.auctionId()); },
                buffer -> { version(buffer); return new ClaimRequest(buffer.readLong()); });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Snapshot(boolean mine, int page, List<Auction> auctions) implements CustomPayload {
        public static final Id<Snapshot> ID = id("snapshot");
        public static final PacketCodec<RegistryByteBuf, Snapshot> CODEC = PacketCodec.of(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo recibe snapshots"); },
                buffer -> {
                    version(buffer);
                    boolean mine = buffer.readUnsignedByte() != 0;
                    int page = buffer.readInt();
                    int count = buffer.readUnsignedByte();
                    if (count > 20) throw new IllegalArgumentException("Demasiadas subastas en una página");
                    List<Auction> auctions = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) auctions.add(readAuction(buffer));
                    return new Snapshot(mine, page, List.copyOf(auctions));
                });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Detail(Auction auction) implements CustomPayload {
        public static final Id<Detail> ID = id("detail");
        public static final PacketCodec<RegistryByteBuf, Detail> CODEC = PacketCodec.of(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo recibe detalles"); },
                buffer -> { version(buffer); return new Detail(readAuction(buffer)); });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Claimables(List<Claimable> items) implements CustomPayload {
        public static final Id<Claimables> ID = id("claimables");
        public static final PacketCodec<RegistryByteBuf, Claimables> CODEC = PacketCodec.of(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo recibe reclamos"); },
                buffer -> {
                    version(buffer);
                    int count = buffer.readUnsignedByte();
                    if (count > 20) throw new IllegalArgumentException("Demasiados reclamos");
                    List<Claimable> items = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        long id = buffer.readLong();
                        String label = readUtf(buffer);
                        int quantity = buffer.readInt();
                        items.add(new Claimable(id, label, quantity));
                    }
                    return new Claimables(List.copyOf(items));
                });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Result(String operation, boolean success, String message, long id, long value) implements CustomPayload {
        public static final Id<Result> ID = AuctionPayloads.id("result");
        public static final PacketCodec<RegistryByteBuf, Result> CODEC = PacketCodec.of(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo recibe resultados"); },
                buffer -> {
                    version(buffer);
                    return new Result(readUtf(buffer), buffer.readBoolean(), readUtf(buffer), buffer.readLong(), buffer.readLong());
                });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    private static Auction readAuction(RegistryByteBuf buffer) {
        String label = readUtf(buffer);
        long id = buffer.readLong();
        int quantity = buffer.readInt();
        long start = buffer.readLong();
        long current = buffer.readLong();
        long minimum = buffer.readLong();
        long endsAt = buffer.readLong();
        boolean seller = buffer.readBoolean();
        boolean highBidder = buffer.readBoolean();
        return new Auction(label, id, quantity, start, current, minimum, endsAt, seller, highBidder);
    }
}
