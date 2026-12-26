package com.aetherium.visual.client;

import com.aetherium.visual.client.network.AuctionPayloads;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Casa de subastas visual. Las pujas, custodia y liquidaciones pertenecen a Paper/Economy. */
public final class AuctionScreen extends DataScreen {
    private boolean mine;
    private int page;
    private TextFieldWidget priceField;
    private TextFieldWidget hoursField;

    AuctionScreen(Screen parent) {
        super(parent, "auction", "Casa de subastas");
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Subastas activas"), button -> {
            mine = false;
            page = 0;
            AuctionData.snapshot = null;
            AuctionData.result = null;
            AuctionClient.browse(false, 0);
            clearAndInit();
        }).dimensions(10, 30, 112, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Mis subastas"), button -> {
            mine = true;
            page = 0;
            AuctionData.snapshot = null;
            AuctionData.result = null;
            AuctionClient.browse(true, 0);
            clearAndInit();
        }).dimensions(128, 30, 92, 20).build());

        priceField = new TextFieldWidget(textRenderer, 10, 58, 88, 18, Text.literal("Precio inicial"));
        priceField.setMaxLength(18);
        priceField.setText("10");
        addDrawableChild(priceField);

        hoursField = new TextFieldWidget(textRenderer, 104, 58, 54, 18, Text.literal("Horas"));
        hoursField.setMaxLength(3);
        hoursField.setText("24");
        addDrawableChild(hoursField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Publicar objeto en mano"), button -> publish())
                .dimensions(164, 57, Math.max(112, Math.min(190, width - 174)), 20).build());

        AuctionPayloads.Snapshot snapshot = AuctionData.snapshot;
        if (snapshot != null && snapshot.mine() == mine && snapshot.page() == page) {
            int rows = Math.min(6, snapshot.auctions().size());
            for (int i = 0; i < rows; i++) {
                AuctionPayloads.Auction auction = snapshot.auctions().get(i);
                int y = 92 + i * 32;
                if (auction.seller()) {
                    addDrawableChild(ButtonWidget.builder(Text.literal("Cancelar"), button ->
                                    AuctionClient.cancel(auction.id()))
                            .dimensions(width - 88, y + 4, 78, 18).build());
                } else {
                    ButtonWidget bid = ButtonWidget.builder(Text.literal("Pujar mínimo"), button ->
                                    AuctionClient.bid(auction.id(), auction.minimumBid()))
                            .dimensions(width - 104, y + 4, 94, 18).build();
                    bid.active = auction.minimumBid() > 0 && !auction.highBidder();
                    addDrawableChild(bid);
                }
            }
        }

        List<AuctionPayloads.Claimable> claimables = AuctionData.claimables;
        for (int i = 0; i < Math.min(2, claimables.size()); i++) {
            AuctionPayloads.Claimable claimable = claimables.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal("Reclamar #" + claimable.id()),
                            button -> AuctionClient.claim(claimable.id()))
                    .dimensions(10 + i * 116, height - 68, 108, 18).build());
        }

        if (page > 0) {
            addDrawableChild(ButtonWidget.builder(Text.literal("Anterior"), button -> changePage(page - 1))
                    .dimensions(10, height - 28, 78, 20).build());
        }
        if (snapshot != null && snapshot.auctions().size() >= 20) {
            addDrawableChild(ButtonWidget.builder(Text.literal("Siguiente"), button -> changePage(page + 1))
                    .dimensions(94, height - 28, 78, 20).build());
        }
        addFooter();

        if (snapshot == null || snapshot.mine() != mine || snapshot.page() != page) {
            AuctionClient.browse(mine, page);
        }
    }

    private void publish() {
        if (client == null || client.player == null) return;
        try {
            long price = Long.parseLong(priceField.getText().trim());
            int hours = Integer.parseInt(hoursField.getText().trim());
            if (price <= 0 || hours < 1 || hours > 168) {
                AuctionData.result = new AuctionPayloads.Result("create", false,
                        "El precio debe ser positivo y la duración debe estar entre 1 y 168 horas.", 0, 0);
                refresh();
                return;
            }
            AuctionClient.create(price, hours, client.player.getInventory().getSelectedSlot());
        } catch (NumberFormatException exception) {
            AuctionData.result = new AuctionPayloads.Result("create", false,
                    "Escribe un precio y una duración válidos.", 0, 0);
            refresh();
        }
    }

    private void changePage(int next) {
        page = Math.max(0, next);
        AuctionData.snapshot = null;
        AuctionClient.browse(mine, page);
        clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawTextWithShadow(textRenderer, "Precio inicial (AC)", 10, 47, 0xFFE7C978);
        context.drawTextWithShadow(textRenderer, "Horas", 104, 47, 0xFFE7C978);

        AuctionPayloads.Snapshot snapshot = AuctionData.snapshot;
        if (snapshot == null || snapshot.mine() != mine || snapshot.page() != page) {
            context.drawTextWithShadow(textRenderer, "Cargando subastas...", 10, 84, 0xFFB9B4CA);
        } else if (snapshot.auctions().isEmpty()) {
            context.drawTextWithShadow(textRenderer, mine ? "No tienes subastas activas." : "No hay subastas activas.",
                    10, 88, 0xFFB9B4CA);
        } else {
            for (int i = 0; i < Math.min(6, snapshot.auctions().size()); i++) {
                AuctionPayloads.Auction auction = snapshot.auctions().get(i);
                int y = 88 + i * 32;
                context.fill(8, y, width - 8, y + 28, 0x77101426);
                String label = auction.label() + " x" + auction.quantity() + "  ·  #" + auction.id();
                context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(label, width - 132),
                        14, y + 3, 0xFFF0ECFA);
                String bid = "Actual: " + auction.currentBid() + " AC  ·  Mínima: "
                        + auction.minimumBid() + " AC  ·  " + Math.max(0, (auction.endsAt() - System.currentTimeMillis()) / 60_000L) + " min";
                context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(bid, width - 132),
                        14, y + 16, 0xFFE7C978);
            }
        }

        if (!AuctionData.claimables.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "Objetos pendientes de reclamar:", 10, height - 82, 0xFFE7C978);
            for (int i = 0; i < Math.min(2, AuctionData.claimables.size()); i++) {
                AuctionPayloads.Claimable item = AuctionData.claimables.get(i);
                context.drawTextWithShadow(textRenderer, item.label() + " x" + item.quantity(),
                        10 + i * 116, height - 48, 0xFFF0ECFA);
            }
        }

        AuctionPayloads.Result result = AuctionData.result;
        if (result != null && !result.message().isBlank()) {
            int color = result.success() ? 0xFF8FE0A0 : 0xFFFF9A8E;
            context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(result.message(), width - 20),
                    10, height - 94, color);
        }
    }
}
