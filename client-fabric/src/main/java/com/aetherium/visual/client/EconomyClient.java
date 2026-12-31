package com.aetherium.visual.client;

import com.aetherium.visual.client.network.EconomyPayloads;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Enlace con AETHERIUM-ECONOMY-AC. Precios, saldo, cobros y entregas los decide siempre el servidor. */
final class EconomyClient {
    record Listing(long id, String label, int quantity, long price, String seller, boolean mine) {}
    record Players(boolean mine, int page, boolean more, int pending, List<Listing> listings, String message) {}

    /** Catálogo de la tienda general, en el orden en que llega. */
    static final Map<String, EconomyPayloads.Offer> catalog = new LinkedHashMap<>();
    static int catalogVersion;
    static long balance = -1;
    static Players players;
    /** Último aviso del servidor (respuesta de compra o mensaje de chat). */
    private static String notice = "";
    private static boolean noticeOk = true;
    private static long noticeAt;
    private static boolean awaitingMenu;
    private static long lastBatchAt;

    private EconomyClient() {}

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(EconomyPayloads.Buy.ID, EconomyPayloads.Buy.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EconomyPayloads.BalanceRequest.ID, EconomyPayloads.BalanceRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EconomyPayloads.PlayersRequest.ID, EconomyPayloads.PlayersRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EconomyPayloads.PlayersAction.ID, EconomyPayloads.PlayersAction.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EconomyPayloads.Catalog.ID, EconomyPayloads.Catalog.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EconomyPayloads.BuyResult.ID, EconomyPayloads.BuyResult.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EconomyPayloads.Balance.ID, EconomyPayloads.Balance.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EconomyPayloads.PlayersData.ID, EconomyPayloads.PlayersData.CODEC);

        ClientPlayNetworking.registerGlobalReceiver(EconomyPayloads.Catalog.ID, (payload, context) ->
                context.client().execute(() -> catalog(context.client(), payload)));
        ClientPlayNetworking.registerGlobalReceiver(EconomyPayloads.BuyResult.ID, (payload, context) ->
                context.client().execute(() -> {
                    notice(payload.message(), payload.success());
                    Sounds.play(payload.success() ? "ui.buy" : "ui.error");
                    requestBalance();
                }));
        ClientPlayNetworking.registerGlobalReceiver(EconomyPayloads.Balance.ID, (payload, context) ->
                context.client().execute(() -> balance = payload.amount()));
        ClientPlayNetworking.registerGlobalReceiver(EconomyPayloads.PlayersData.ID, (payload, context) ->
                context.client().execute(() -> {
                    players = parse(payload.json());
                    if (context.client().gui.screen() instanceof PlayerMarketScreen screen) screen.refresh();
                }));
        // Los comandos de Economy responden por chat; las pantallas de comercio muestran esa respuesta.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            var screen = Minecraft.getInstance().gui.screen();
            if (!overlay && (screen instanceof CatalogScreen || screen instanceof PlayerMarketScreen)) {
                notice(message.getString().replaceAll("§.", ""), true);
            }
        });
    }

    private static void catalog(Minecraft client, EconomyPayloads.Catalog batch) {
        if (!EconomyPayloads.SHOP_ID.equals(batch.shop())) return;
        for (EconomyPayloads.Offer offer : batch.offers()) catalog.put(offer.material(), offer);
        catalogVersion++;
        // "/tienda" escrito a mano abre la interfaz; si la pidió el menú, ya está abierta (o se cerró a propósito).
        long now = System.currentTimeMillis();
        boolean typed = !awaitingMenu && now - lastBatchAt > 5000;
        awaitingMenu = false;
        lastBatchAt = now;
        if (typed && (client.gui.screen() == null || client.gui.screen() instanceof ChatScreen)) {
            requestBalance();
            client.gui.setScreen(new CatalogScreen(null));
        }
    }

    /** true si el servidor tiene la tienda general de Economy. */
    static boolean hasCatalog() {
        return ClientPlayNetworking.canSend(EconomyPayloads.Buy.ID);
    }

    /** Pide el catálogo con el mismo comando que usaría el jugador. */
    static void requestCatalog() {
        awaitingMenu = true;
        command("tienda");
        requestBalance();
    }

    static void command(String command) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.connection.sendCommand(command);
    }

    static void requestBalance() {
        if (ClientPlayNetworking.canSend(EconomyPayloads.BalanceRequest.ID))
            ClientPlayNetworking.send(new EconomyPayloads.BalanceRequest());
    }

    static void notice(String message, boolean ok) {
        notice = message;
        noticeOk = ok;
        noticeAt = System.currentTimeMillis();
    }

    /** El aviso reciente, o cadena vacía. */
    static String notice() {
        return System.currentTimeMillis() - noticeAt < 7000 ? notice : "";
    }

    static int noticeColor() {
        return noticeOk ? 0xFF8FE0A0 : 0xFFFF9A8E;
    }

    static void clearNotice() {
        noticeAt = 0;
    }

    static void clear() {
        catalog.clear();
        catalogVersion++;
        balance = -1;
        players = null;
        noticeAt = 0;
        awaitingMenu = false;
        lastBatchAt = 0;
    }

    private static Players parse(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            List<Listing> listings = new ArrayList<>();
            for (JsonElement element : o.getAsJsonArray("listings")) {
                JsonObject l = element.getAsJsonObject();
                listings.add(new Listing(l.get("id").getAsLong(), l.get("label").getAsString(),
                        l.get("quantity").getAsInt(), l.get("price").getAsLong(),
                        l.get("seller").getAsString(), l.get("mine").getAsBoolean()));
            }
            return new Players(o.get("mine").getAsBoolean(), o.get("page").getAsInt(), o.get("more").getAsBoolean(),
                    o.get("pending").getAsInt(), List.copyOf(listings), o.get("message").getAsString());
        } catch (RuntimeException exception) {
            return new Players(false, 0, false, 0, List.of(), "Respuesta del mercado no válida.");
        }
    }
}
