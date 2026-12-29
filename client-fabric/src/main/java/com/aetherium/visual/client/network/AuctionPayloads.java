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
import net.minecraft.resources.ResourceLocation;

/** Protocolo binario compatible con AuctionNetworkBridge de AETHERIUM-ECONOMY-AC (v1). */
public final class AuctionPayloads {
    private static final int PROTOCOL = 1;
    private static final String PREFIX = "auction_";

    private AuctionPayloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("aetherium", PREFIX + path));
    }

    private static void version(RegistryFriendlyByteBuf buffer) {
        int value = buffer.readUnsignedByte();
        if (value != PROTOCOL) throw new IllegalArgumentException("Protocolo de subastas incompatible: " + value);
    }

    private static void writeUtf(RegistryFriendlyByteBuf buffer, String value) {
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

    private static String readUtf(RegistryFriendlyByteBuf buffer) {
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

    public record BrowseRequest(int page) implements CustomPacketPayload {
        public static final Type<BrowseRequest> ID = id("browse_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, BrowseRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeInt(payload.page()); },
                buffer -> { version(buffer); return new BrowseRequest(buffer.readInt()); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record MineRequest(int page) implements CustomPacketPayload {
        public static final Type<MineRequest> ID = id("mine_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, MineRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeInt(payload.page()); },
                buffer -> { version(buffer); return new MineRequest(buffer.readInt()); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record DetailRequest(long auctionId) implements CustomPacketPayload {
        public static final Type<DetailRequest> ID = id("detail_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, DetailRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeLong(payload.auctionId()); },
                buffer -> { version(buffer); return new DetailRequest(buffer.readLong()); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record CreateRequest(long price, int hours, int slot) implements CustomPacketPayload {
        public static final Type<CreateRequest> ID = id("create_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, CreateRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> {
                    buffer.writeByte(PROTOCOL); buffer.writeLong(payload.price());
                    buffer.writeInt(payload.hours()); buffer.writeInt(payload.slot());
                },
                buffer -> {
                    version(buffer);
                    return new CreateRequest(buffer.readLong(), buffer.readInt(), buffer.readInt());
                });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record BidRequest(long auctionId, long amount) implements CustomPacketPayload {
        public static final Type<BidRequest> ID = id("bid_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, BidRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> {
                    buffer.writeByte(PROTOCOL); buffer.writeLong(payload.auctionId()); buffer.writeLong(payload.amount());
                },
                buffer -> { version(buffer); return new BidRequest(buffer.readLong(), buffer.readLong()); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record CancelRequest(long auctionId) implements CustomPacketPayload {
        public static final Type<CancelRequest> ID = id("cancel_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, CancelRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeLong(payload.auctionId()); },
                buffer -> { version(buffer); return new CancelRequest(buffer.readLong()); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record ClaimRequest(long auctionId) implements CustomPacketPayload {
        public static final Type<ClaimRequest> ID = id("claim_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, ClaimRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { buffer.writeByte(PROTOCOL); buffer.writeLong(payload.auctionId()); },
                buffer -> { version(buffer); return new ClaimRequest(buffer.readLong()); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Snapshot(boolean mine, int page, List<Auction> auctions) implements CustomPacketPayload {
        public static final Type<Snapshot> ID = id("snapshot");
        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = StreamCodec.ofMember(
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
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Detail(Auction auction) implements CustomPacketPayload {
        public static final Type<Detail> ID = id("detail");
        public static final StreamCodec<RegistryFriendlyByteBuf, Detail> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo recibe detalles"); },
                buffer -> { version(buffer); return new Detail(readAuction(buffer)); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Claimables(List<Claimable> items) implements CustomPacketPayload {
        public static final Type<Claimables> ID = id("claimables");
        public static final StreamCodec<RegistryFriendlyByteBuf, Claimables> CODEC = StreamCodec.ofMember(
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
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Result(String operation, boolean success, String message, long id, long value) implements CustomPacketPayload {
        public static final Type<Result> ID = AuctionPayloads.id("result");
        public static final StreamCodec<RegistryFriendlyByteBuf, Result> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo recibe resultados"); },
                buffer -> {
                    version(buffer);
                    return new Result(readUtf(buffer), buffer.readBoolean(), readUtf(buffer), buffer.readLong(), buffer.readLong());
                });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    private static Auction readAuction(RegistryFriendlyByteBuf buffer) {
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
