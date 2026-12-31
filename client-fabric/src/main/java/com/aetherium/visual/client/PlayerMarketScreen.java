package com.aetherium.visual.client;

import com.aetherium.visual.client.network.EconomyPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.Locale;

/** Mercado de jugadores: las ofertas de "/mercado" de AetheriumEconomy. */
public final class PlayerMarketScreen extends DataScreen {
    private static final int ROW = 26;
    private boolean mine;
    private int page;
    private long confirmId;
    private boolean requested;
    private String price = "100";
    private EditBox priceField;

    PlayerMarketScreen(Screen parent) {
        super(parent, "market", "Mercado de jugadores");
    }

    @Override
    protected String artwork() {
        return "market";
    }

    /** Las filas que caben; Control manda hasta 6 ofertas por página. */
    private int rows() {
        return Math.max(1, Math.min(6, (height - 76 - 46) / ROW));
    }

    private void request() {
        stopWaiting();
        if (ClientPlayNetworking.canSend(EconomyPayloads.PlayersRequest.ID)) {
            ClientPlayNetworking.send(new EconomyPayloads.PlayersRequest(
                    (mine ? "mis" : "ver") + "|" + page + "|" + rows()));
        }
    }

    private void act(String order) {
        confirmId = 0;
        EconomyClient.clearNotice();
        if (ClientPlayNetworking.canSend(EconomyPayloads.PlayersAction.ID)) {
            ClientPlayNetworking.send(new EconomyPayloads.PlayersAction(order));
        }
    }

    private void show(boolean own, int next) {
        mine = own;
        page = Math.max(0, next);
        confirmId = 0;
        EconomyClient.players = null;
        request();
        rebuildWidgets();
    }

    private EconomyClient.Players data() {
        EconomyClient.Players data = EconomyClient.players;
        return data != null && data.mine() == mine && data.page() == page ? data : null;
    }

    @Override
    protected void init() {
        SkinButton offers = SkinButton.builder(Component.literal("Ofertas"), b -> show(false, 0))
                .bounds(10, 24, 76, 18).build();
        offers.active = mine;
        addRenderableWidget(offers);
        SkinButton own = SkinButton.builder(Component.literal("Mis ofertas"), b -> show(true, 0))
                .bounds(90, 24, 86, 18).build();
        own.active = !mine;
        addRenderableWidget(own);

        priceField = new EditBox(font, 10, 52, 70, 18, Component.literal("Precio total"));
        priceField.setMaxLength(12);
        priceField.setValue(price);
        priceField.setResponder(value -> price = value);
        addRenderableWidget(priceField);
        addRenderableWidget(SkinButton.builder(Component.literal("Vender lo que tengo en la mano"), b -> {
            if (price.strip().matches("[1-9][0-9]{0,11}")) act("vender|" + price.strip());
            else EconomyClient.notice("Escribe un precio válido en AC.", false);
        }).bounds(84, 51, Math.min(190, width - 94), 20).build());

        EconomyClient.Players data = data();
        if (data != null) {
            for (int i = 0; i < data.listings().size(); i++) {
                EconomyClient.Listing listing = data.listings().get(i);
                int y = 76 + i * ROW;
                boolean confirm = confirmId == listing.id();
                String label = listing.mine() ? "Cancelar" : confirm ? "¿Confirmar?" : "Comprar";
                addRenderableWidget(SkinButton.builder(Component.literal(label), b -> {
                    if (listing.mine()) act("cancelar|" + listing.id());
                    else if (confirm) act("comprar|" + listing.id());
                    else {
                        confirmId = listing.id();
                        rebuildWidgets();
                    }
                }).bounds(width - 92, y + 3, 80, 18).build());
            }
        }

        SkinButton previous = SkinButton.builder(Component.literal("<"), b -> show(mine, page - 1))
                .bounds(10, height - 28, 24, 20).build();
        previous.active = page > 0;
        addRenderableWidget(previous);
        SkinButton next = SkinButton.builder(Component.literal(">"), b -> show(mine, page + 1))
                .bounds(38, height - 28, 24, 20).build();
        next.active = data != null && data.more();
        addRenderableWidget(next);
        int pending = EconomyClient.players == null ? 0 : EconomyClient.players.pending();
        SkinButton claim = SkinButton.builder(Component.literal("Reclamar (" + pending + ")"), b -> act("reclamar"))
                .bounds(180, 24, 90, 18).build();
        claim.active = pending > 0;
        addRenderableWidget(claim);
        addFooter();

        if (!requested) {
            requested = true;
            EconomyClient.requestBalance();
            request();
        }
    }

    /** Economy solo da el nombre del objeto; si no está renombrado, ese nombre identifica el icono. */
    private static ItemStack icon(String label) {
        Identifier id = Identifier.tryParse(label.toLowerCase(Locale.ROOT).replace(' ', '_'));
        if (id == null) return ItemStack.EMPTY;
        var item = BuiltInRegistries.ITEM.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        super.extractBackground(context);
        EconomyClient.Players data = data();
        if (data == null) return;
        for (int i = 0; i < data.listings().size(); i++) {
            int y = 76 + i * ROW;
            context.fill(8, y, width - 8, y + ROW - 2, 0xAA101426);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        super.extractRenderState(context);
        if (EconomyClient.balance >= 0) {
            String text = EconomyClient.balance + " AC";
            context.text(font, text, width - font.width(text) - 10, 10, 0xFFF4C14B);
        }
        context.text(font, "Precio total (AC)", 10, 43, 0xFFE7C978);

        EconomyClient.Players data = data();
        if (data == null) {
            context.text(font, waitingText("Cargando ofertas...",
                    ClientPlayNetworking.canSend(EconomyPayloads.PlayersRequest.ID)), 10, 82, 0xFFB9B4CA);
        } else {
            stopWaiting();
            if (!data.message().isEmpty()) {
                context.text(font, data.message(), 10, 82, 0xFFFFB070);
            } else if (data.listings().isEmpty()) {
                context.text(font, mine ? "No tienes ofertas activas." : "No hay ofertas todavía.", 10, 82, 0xFFB9B4CA);
            }
            for (int i = 0; i < data.listings().size(); i++) {
                EconomyClient.Listing listing = data.listings().get(i);
                int y = 76 + i * ROW;
                ItemStack icon = icon(listing.label());
                if (!icon.isEmpty()) context.item(icon, 12, y + 4);
                String name = (icon.isEmpty() ? listing.label() : icon.getHoverName().getString())
                        + " x" + listing.quantity();
                context.text(font, font.plainSubstrByWidth(name, width - 134), 34, y + 3, 0xFFF0ECFA);
                String detail = listing.price() + " AC · " + (listing.mine() ? "tu oferta" : listing.seller())
                        + " · #" + listing.id();
                context.text(font, font.plainSubstrByWidth(detail, width - 134), 34, y + 13, 0xFFE7C978);
            }
        }
        String notice = EconomyClient.notice();
        if (!notice.isEmpty()) {
            context.centeredText(font, font.plainSubstrByWidth(notice, width - 16),
                    width / 2, height - 40, EconomyClient.noticeColor());
        }
    }
}
