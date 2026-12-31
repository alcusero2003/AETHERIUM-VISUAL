package com.aetherium.visual.client;

import com.aetherium.visual.client.network.AuctionPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Registro y transporte del protocolo de subastas de AETHERIUM-ECONOMY-AC. */
final class AuctionClient {
    private AuctionClient() {}

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(AuctionPayloads.BrowseRequest.ID, AuctionPayloads.BrowseRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AuctionPayloads.MineRequest.ID, AuctionPayloads.MineRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AuctionPayloads.DetailRequest.ID, AuctionPayloads.DetailRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AuctionPayloads.CreateRequest.ID, AuctionPayloads.CreateRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AuctionPayloads.BidRequest.ID, AuctionPayloads.BidRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AuctionPayloads.CancelRequest.ID, AuctionPayloads.CancelRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AuctionPayloads.ClaimRequest.ID, AuctionPayloads.ClaimRequest.CODEC);

        PayloadTypeRegistry.clientboundPlay().register(AuctionPayloads.Snapshot.ID, AuctionPayloads.Snapshot.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AuctionPayloads.Detail.ID, AuctionPayloads.Detail.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AuctionPayloads.Claimables.ID, AuctionPayloads.Claimables.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AuctionPayloads.Result.ID, AuctionPayloads.Result.CODEC);

        ClientPlayNetworking.registerGlobalReceiver(AuctionPayloads.Snapshot.ID, (payload, context) ->
                context.client().execute(() -> {
                    AuctionData.snapshot = payload;
                    if (context.client().gui.screen() instanceof AuctionScreen screen) screen.refresh();
                }));
        ClientPlayNetworking.registerGlobalReceiver(AuctionPayloads.Detail.ID, (payload, context) ->
                context.client().execute(() -> {
                    AuctionData.detail = payload.auction();
                    if (context.client().gui.screen() instanceof AuctionScreen screen) screen.refresh();
                }));
        ClientPlayNetworking.registerGlobalReceiver(AuctionPayloads.Claimables.ID, (payload, context) ->
                context.client().execute(() -> {
                    AuctionData.claimables = payload.items();
                    if (context.client().gui.screen() instanceof AuctionScreen screen) screen.refresh();
                }));
        ClientPlayNetworking.registerGlobalReceiver(AuctionPayloads.Result.ID, (payload, context) ->
                context.client().execute(() -> {
                    AuctionData.result = payload;
                    Sounds.play(payload.success() ? "ui.buy" : "ui.error");
                    if (context.client().gui.screen() instanceof AuctionScreen screen) {
                        if (payload.success()) screen.reload();
                        screen.refresh();
                    }
                }));
    }

    static void browse(boolean mine, int page) {
        if (mine) {
            if (ClientPlayNetworking.canSend(AuctionPayloads.MineRequest.ID))
                ClientPlayNetworking.send(new AuctionPayloads.MineRequest(page));
        } else if (ClientPlayNetworking.canSend(AuctionPayloads.BrowseRequest.ID)) {
            ClientPlayNetworking.send(new AuctionPayloads.BrowseRequest(page));
        }
    }

    static void create(long price, int hours, int slot) {
        if (ClientPlayNetworking.canSend(AuctionPayloads.CreateRequest.ID))
            ClientPlayNetworking.send(new AuctionPayloads.CreateRequest(price, hours, slot));
    }

    static void bid(long id, long amount) {
        if (ClientPlayNetworking.canSend(AuctionPayloads.BidRequest.ID))
            ClientPlayNetworking.send(new AuctionPayloads.BidRequest(id, amount));
    }

    static void cancel(long id) {
        if (ClientPlayNetworking.canSend(AuctionPayloads.CancelRequest.ID))
            ClientPlayNetworking.send(new AuctionPayloads.CancelRequest(id));
    }

    static void claim(long id) {
        if (ClientPlayNetworking.canSend(AuctionPayloads.ClaimRequest.ID))
            ClientPlayNetworking.send(new AuctionPayloads.ClaimRequest(id));
    }

    static void clear() {
        AuctionData.reset();
    }
}
