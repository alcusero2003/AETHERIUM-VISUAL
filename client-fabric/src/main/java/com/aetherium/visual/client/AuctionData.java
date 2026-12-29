package com.aetherium.visual.client;

import com.aetherium.visual.client.network.AuctionPayloads;

import java.util.List;

/** Última respuesta recibida de AETHERIUM-ECONOMY; nunca decide precios ni resultados. */
final class AuctionData {
    static AuctionPayloads.Snapshot snapshot;
    static AuctionPayloads.Auction detail;
    static List<AuctionPayloads.Claimable> claimables = List.of();
    static AuctionPayloads.Result result;

    private AuctionData() {}

    static void reset() {
        snapshot = null;
        detail = null;
        claimables = List.of();
        result = null;
    }
}
