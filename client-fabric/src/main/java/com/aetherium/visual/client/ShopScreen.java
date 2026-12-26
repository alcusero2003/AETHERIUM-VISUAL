package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Locale;

/** Tienda: el precio, el stock y la compra los decide AetheriumEconomy. */
public final class ShopScreen extends DataScreen {
    private static final int[] AMOUNTS = {1, 8, 16, 64};
    private static final int CARD_W = 150;
    private static final int CARD_H = 40;
    private static final Identifier BUY_BUTTON = Identifier.of("aetherium",
            "textures/gui/commerce/buy_button.png");

    private int amount;
    private int page;

    ShopScreen(Screen parent) {
        super(parent, "shop", "Tienda");
    }

    private static void send(net.minecraft.network.packet.CustomPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    private static ItemStack stack(String material) {
        Identifier id = Identifier.tryParse(material.toLowerCase(Locale.ROOT));
        return id == null ? ItemStack.EMPTY : new ItemStack(Registries.ITEM.get(id));
    }

    private int columns() {
        return Math.max(1, (width - 16) / (CARD_W + 6));
    }

    private int perPage() {
        return columns() * Math.max(1, (height - 100) / (CARD_H + 4));
    }

    @Override
    protected void init() {
        GameData.Shop data = GameData.shop;
        if (data != null) {
            for (int i = 0; i < Math.min(data.shops().size(), 6); i++) {
                GameData.Entry shop = data.shops().get(i);
                ButtonWidget tab = ButtonWidget.builder(Text.literal(shop.name()), b -> {
                    page = 0;
                    send(new GamePayloads.ShopRequest(shop.id() + "|0"));
                }).dimensions(10 + i * 84, 26, 80, 18).build();
                tab.active = !shop.id().equals(data.shop());
                addDrawableChild(tab);
            }
            int pages = Math.max(1, (data.items().size() + perPage() - 1) / perPage());
            page = Math.min(page, pages - 1);
            for (int i = page * perPage(); i < Math.min(data.items().size(), (page + 1) * perPage()); i++) {
                GameData.Item item = data.items().get(i);
                int n = i - page * perPage();
                int quantity = Math.min(AMOUNTS[amount], stack(item.material()).getMaxCount());
                ButtonWidget buy = ButtonWidget.builder(Text.empty(), b ->
                                send(new GamePayloads.ShopBuy(data.shop() + "|" + item.material() + "|" + quantity)))
                        .dimensions(10 + (n % columns()) * (CARD_W + 6) + 70,
                                52 + (n / columns()) * (CARD_H + 4) + 20, 76, 18).build();
                buy.active = item.stock() >= quantity && item.price() > 0;
                addDrawableChild(buy);
            }
            if (pages > 1 || data.pages() > 1) {
                addDrawableChild(ButtonWidget.builder(Text.literal("Página " + (page + 1) + "/" + pages), b -> {
                    if (page + 1 < pages) {
                        page++;
                        clearAndInit();
                    } else {
                        page = 0;
                        int nextCatalogPage = data.page() + 1 < data.pages() ? data.page() + 1 : 0;
                        send(new GamePayloads.ShopRequest(data.shop() + "|" + nextCatalogPage));
                    }
                }).dimensions(10, height - 28, 70, 20).build());
            }
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Cantidad: " + AMOUNTS[amount]), b -> {
            amount = (amount + 1) % AMOUNTS.length;
            clearAndInit();
        }).dimensions(84, height - 28, 76, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reclamar"),
                b -> send(new GamePayloads.ShopBuy("reclamar"))).dimensions(164, height - 28, 60, 20).build());
        addFooter();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        GameData.Shop data = GameData.shop;
        super.render(context, mouseX, mouseY, delta);
        if (data == null) {
            context.drawTextWithShadow(textRenderer, "Cargando tienda...", 10, 52, 0xFFAAA4C0);
            return;
        }
        if (!data.message().isBlank()) {
            context.drawTextWithShadow(textRenderer, data.message(), 10, 52, 0xFFFFB070);
        }
        context.drawTextWithShadow(textRenderer, "Catálogo " + (data.page() + 1) + "/" + data.pages(),
                Math.max(10, width - 110), 42, 0xFFAAA4C0);
        for (int i = page * perPage(); i < Math.min(data.items().size(), (page + 1) * perPage()); i++) {
            GameData.Item item = data.items().get(i);
            int n = i - page * perPage();
            int x = 10 + (n % columns()) * (CARD_W + 6);
            int y = 52 + (n / columns()) * (CARD_H + 4);
            context.drawBorder(x, y, CARD_W, CARD_H, 0x66FFFFFF);
            ItemStack stack = stack(item.material());
            context.drawItem(stack, x + 4, y + 4);
            context.drawTextWithShadow(textRenderer,
                    textRenderer.trimToWidth(stack.getName().getString(), CARD_W - 28), x + 24, y + 6, 0xFFFFFFFF);
            context.drawTextWithShadow(textRenderer, item.price() + " AC", x + 4, y + 22, 0xFFE7C978);
            context.drawTextWithShadow(textRenderer, "Stock " + item.stock(), x + 4, y + 31, 0xFFAAA4C0);

            // La imagen es solo la presentación; el área clicable sigue siendo el botón real.
            context.drawTexture(RenderLayer::getGuiTextured, BUY_BUTTON,
                    x + 70, y + 20, 0, 0, 76, 18, 1024, 1024, 1024, 1024);
        }
    }
}
