package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Punto de entrada único para las tiendas y los mercados de AETHERIUM. */
public final class CommerceScreen extends DataScreen {
    CommerceScreen(Screen parent) {
        super(parent, "commerce", "Comercio");
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = Math.max(58, height / 2 - 58);
        addDrawableChild(ButtonWidget.builder(Text.literal("Tienda general"), button -> {
            if (ClientPlayNetworking.canSend(GamePayloads.ShopRequest.ID)) {
                ClientPlayNetworking.send(new GamePayloads.ShopRequest("aetherium:vanilla|0"));
                client.setScreen(new ShopScreen(this));
            }
        }).dimensions(center - 112, top, 224, 24).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Casa de subastas"), button -> {
            client.setScreen(new AuctionScreen(this));
        }).dimensions(center - 112, top + 32, 224, 24).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Mercado de jugadores"), button -> {
            client.setScreen(new MenuSectionScreen(this, "market", "Mercado de jugadores", null));
        }).dimensions(center - 112, top + 64, 224, 24).build());

        addFooter();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        paragraph(context, "Compra materiales del mundo, participa en subastas y consulta las ofertas de otros aventureros. Todas las operaciones y los precios se validan en el servidor.",
                width / 2 - 150, Math.max(34, height / 2 - 92), 300, 0xFFE7E2F2);
    }
}
