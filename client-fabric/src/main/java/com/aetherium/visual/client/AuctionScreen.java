package com.aetherium.visual.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.aetherium.visual.client.network.AuctionPayloads;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Casa de subastas visual. Las pujas, custodia y liquidaciones pertenecen a Paper/Economy. */
public final class AuctionScreen extends DataScreen {
    private boolean mine;
    private int page;
    private boolean requestSent;
    private int scroll;
    private EditBox priceField;
    private EditBox hoursField;

    AuctionScreen(Screen parent) {
        super(parent, "auction", "Casa de subastas");
    }

    @Override
    protected String artwork() {
        return "auction";
    }

    private static final int TOP = 82;

    /** Filas que caben sin tapar los reclamos ni los botones de abajo. */
    private int rows() {
        int reserved = AuctionData.claimables.isEmpty() ? 44 : 108;
        return Math.max(1, (height - TOP - reserved) / 32);
    }

    /** Vuelve a pedir la lista después de una operación. */
    void reload() {
        AuctionClient.browse(mine, page);
        EconomyClient.requestBalance();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        AuctionPayloads.Snapshot snapshot = AuctionData.snapshot;
        int max = snapshot == null ? 0 : Math.max(0, snapshot.auctions().size() - rows());
        int target = Math.max(0, Math.min(max, scroll - (int) Math.signum(vertical)));
        if (target == scroll) return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
        scroll = target;
        rebuildWidgets();
        return true;
    }

    @Override
    protected void init() {
        addRenderableWidget(SkinButton.builder(Component.literal("Subastas activas"), button -> {
            mine = false;
            page = 0;
            AuctionData.snapshot = null;
            stopWaiting();
            AuctionData.result = null;
            rebuildWidgets();
        }).bounds(10, 25, 112, 20).build());

        addRenderableWidget(SkinButton.builder(Component.literal("Mis subastas"), button -> {
            mine = true;
            page = 0;
            AuctionData.snapshot = null;
            stopWaiting();
            AuctionData.result = null;
            rebuildWidgets();
        }).bounds(128, 25, 92, 20).build());

        priceField = new EditBox(font, 10, 58, 88, 18, Component.literal("Precio inicial"));
        priceField.setMaxLength(18);
        priceField.setValue("10");
        addRenderableWidget(priceField);

        hoursField = new EditBox(font, 104, 58, 54, 18, Component.literal("Horas"));
        hoursField.setMaxLength(3);
        hoursField.setValue("24");
        addRenderableWidget(hoursField);

        addRenderableWidget(SkinButton.builder(Component.literal("Publicar objeto en mano"), button -> publish())
                .bounds(164, 57, Math.max(112, Math.min(190, width - 174)), 20).build());

        AuctionPayloads.Snapshot snapshot = AuctionData.snapshot;
        if (snapshot != null && snapshot.mine() == mine && snapshot.page() == page) {
            scroll = Math.max(0, Math.min(scroll, snapshot.auctions().size() - rows()));
            for (int i = 0; i < Math.min(rows(), snapshot.auctions().size() - scroll); i++) {
                AuctionPayloads.Auction auction = snapshot.auctions().get(scroll + i);
                int y = TOP + 4 + i * 32;
                if (auction.seller()) {
                    addRenderableWidget(SkinButton.builder(Component.literal("Cancelar"), button ->
                                    AuctionClient.cancel(auction.id()))
                            .bounds(width - 88, y + 4, 78, 18).build());
                } else {
                    SkinButton bid = SkinButton.builder(Component.literal("Pujar mínimo"), button ->
                                    AuctionClient.bid(auction.id(), auction.minimumBid()))
                            .bounds(width - 104, y + 4, 94, 18).build();
                    bid.active = auction.minimumBid() > 0 && !auction.highBidder();
                    addRenderableWidget(bid);
                }
            }
        }

        List<AuctionPayloads.Claimable> claimables = AuctionData.claimables;
        for (int i = 0; i < Math.min(2, claimables.size()); i++) {
            AuctionPayloads.Claimable claimable = claimables.get(i);
            addRenderableWidget(SkinButton.builder(Component.literal("Reclamar #" + claimable.id()),
                            button -> AuctionClient.claim(claimable.id()))
                    .bounds(10 + i * 116, height - 80, 108, 18).build());
        }

        if (page > 0) {
            addRenderableWidget(SkinButton.builder(Component.literal("Anterior"), button -> changePage(page - 1))
                    .bounds(10, height - 28, 78, 20).build());
        }
        if (snapshot != null && snapshot.auctions().size() >= 20) {
            addRenderableWidget(SkinButton.builder(Component.literal("Siguiente"), button -> changePage(page + 1))
                    .bounds(94, height - 28, 78, 20).build());
        }
        addFooter();

        if (!requestSent) EconomyClient.requestBalance();
        if (!requestSent || snapshot == null || snapshot.mine() != mine || snapshot.page() != page) {
            requestSent = true;
            AuctionClient.browse(mine, page);
        }
    }

    private void publish() {
        if (minecraft == null || minecraft.player == null) return;
        try {
            long price = Long.parseLong(priceField.getValue().trim());
            int hours = Integer.parseInt(hoursField.getValue().trim());
            if (price <= 0 || hours < 1 || hours > 168) {
                AuctionData.result = new AuctionPayloads.Result("create", false,
                        "El precio debe ser positivo y la duración debe estar entre 1 y 168 horas.", 0, 0);
                refresh();
                return;
            }
            AuctionClient.create(price, hours, minecraft.player.getInventory().getSelectedSlot());
        } catch (NumberFormatException exception) {
            AuctionData.result = new AuctionPayloads.Result("create", false,
                    "Escribe un precio y una duración válidos.", 0, 0);
            refresh();
        }
    }

    private void changePage(int next) {
        page = Math.max(0, next);
        AuctionData.snapshot = null;
        stopWaiting();
        rebuildWidgets();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        super.extractBackground(context);
        AuctionPayloads.Snapshot snapshot = AuctionData.snapshot;
        if (snapshot == null || snapshot.mine() != mine || snapshot.page() != page) return;
        for (int i = 0; i < Math.min(rows(), snapshot.auctions().size() - scroll); i++) {
            int y = TOP + i * 32;
            context.fill(8, y, width - 8, y + 28, 0x99101426);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);
        if (EconomyClient.balance >= 0) {
            String balance = EconomyClient.balance + " AC";
            context.text(font, balance, width - font.width(balance) - 10, 10, 0xFFF4C14B);
        }
        context.text(font, "Precio inicial (AC)", 10, 48, 0xFFE7C978);
        context.text(font, "Horas", 104, 48, 0xFFE7C978);

        AuctionPayloads.Snapshot snapshot = AuctionData.snapshot;
        if (snapshot == null || snapshot.mine() != mine || snapshot.page() != page) {
            context.text(font, waitingText("Cargando subastas...",
                    ClientPlayNetworking.canSend(AuctionPayloads.BrowseRequest.ID)), 10, 84, 0xFFB9B4CA);
        } else if (snapshot.auctions().isEmpty()) {
            stopWaiting();
            context.text(font, mine ? "No tienes subastas activas." : "No hay subastas activas.",
                    10, 88, 0xFFB9B4CA);
        } else {
            stopWaiting();
            for (int i = 0; i < Math.min(rows(), snapshot.auctions().size() - scroll); i++) {
                AuctionPayloads.Auction auction = snapshot.auctions().get(scroll + i);
                int y = TOP + i * 32;
                String label = auction.label() + " x" + auction.quantity() + "  ·  #" + auction.id();
                context.text(font, font.plainSubstrByWidth(label, width - 132),
                        14, y + 3, 0xFFF0ECFA);
                String bid = "Actual: " + auction.currentBid() + " AC  ·  Mínima: "
                        + auction.minimumBid() + " AC  ·  " + Math.max(0, (auction.endsAt() - System.currentTimeMillis()) / 60_000L) + " min";
                context.text(font, font.plainSubstrByWidth(bid, width - 132),
                        14, y + 16, 0xFFE7C978);
            }
        }

        if (!AuctionData.claimables.isEmpty()) {
            context.text(font, "Objetos pendientes de reclamar:", 10, height - 94, 0xFFE7C978);
            for (int i = 0; i < Math.min(2, AuctionData.claimables.size()); i++) {
                AuctionPayloads.Claimable item = AuctionData.claimables.get(i);
                context.text(font, item.label() + " x" + item.quantity(),
                        10 + i * 116, height - 58, 0xFFF0ECFA);
            }
        }

        AuctionPayloads.Result result = AuctionData.result;
        if (result != null && !result.message().isBlank()) {
            int color = result.success() ? 0xFF8FE0A0 : 0xFFFF9A8E;
            context.text(font, font.plainSubstrByWidth(result.message(), width - 20),
                    10, height - 40, color);
        }
    }
}
