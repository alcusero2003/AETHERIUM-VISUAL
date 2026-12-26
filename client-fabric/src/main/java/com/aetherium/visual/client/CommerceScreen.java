package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Centro visual de Comercio: las operaciones siguen siendo validadas por Paper/Economy. */
public final class CommerceScreen extends DataScreen {
    private static final Identifier STORE = texture("general_store");
    private static final Identifier AUCTION = texture("auction_house");
    private static final Identifier MARKET = texture("player_market");
    private static final Identifier GODDESS = texture("commerce_goddess");
    private static final Identifier FRAME = texture("commerce_frame");
    private static final Identifier ORNAMENT = texture("cart_ornament");

    private static Identifier texture(String name) {
        return Identifier.of("aetherium", "textures/gui/commerce/" + name + ".png");
    }

    CommerceScreen(Screen parent) {
        super(parent, "commerce", "Comercio");
    }

    private int buttonTop() {
        return Math.max(70, height / 2 - 70);
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = buttonTop();
        addDrawableChild(ButtonWidget.builder(Text.literal("Tienda general"), button -> {
            if (ClientPlayNetworking.canSend(GamePayloads.ShopRequest.ID)) {
                ClientPlayNetworking.send(new GamePayloads.ShopRequest("aetherium:vanilla|0"));
                client.setScreen(new ShopScreen(this));
            }
        }).dimensions(center - 118, top, 236, 40).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Casa de subastas"), button -> {
            client.setScreen(new AuctionScreen(this));
        }).dimensions(center - 118, top + 50, 236, 40).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Mercado de jugadores"), button -> {
            client.setScreen(new MenuSectionScreen(this, "market", "Mercado de jugadores", null));
        }).dimensions(center - 118, top + 100, 236, 40).build());

        addFooter();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int center = width / 2;
        int top = buttonTop();
        drawIcon(context, STORE, center - 110, top + 3, 34);
        drawIcon(context, AUCTION, center - 110, top + 53, 34);
        drawIcon(context, MARKET, center - 110, top + 103, 34);

        // La ilustración se mantiene en una columna lateral para no tapar los controles.
        if (width >= 620) {
            int frameX = width - 142;
            int frameY = Math.max(48, height / 2 - 105);
            context.drawTexture(RenderLayer::getGuiTextured, FRAME, frameX, frameY,
                    0, 0, 126, 190, 1024, 1024, 1024, 1024);
            context.drawTexture(RenderLayer::getGuiTextured, GODDESS, frameX + 9, frameY + 10,
                    0, 0, 108, 170, 1024, 1024, 1024, 1024);
        }
        drawIcon(context, ORNAMENT, center - 132, 7, 20);
        paragraph(context,
                "Compra materiales del mundo, participa en subastas y consulta las ofertas de otros aventureros. Todas las operaciones y los precios se validan en el servidor.",
                Math.max(12, center - 150), Math.min(height - 42, top + 151), 300, 0xFFE7E2F2);
    }

    private void drawIcon(DrawContext context, Identifier texture, int x, int y, int size) {
        context.drawTexture(RenderLayer::getGuiTextured, texture, x, y,
                0, 0, size, size, 1024, 1024, 1024, 1024);
    }
}
