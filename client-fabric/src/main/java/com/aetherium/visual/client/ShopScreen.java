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

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Tienda filtrada y paginada en Paper; precios, stock y compras siguen siendo del servidor. */
public final class ShopScreen extends DataScreen {
    private static final int[] AMOUNTS = {1, 8, 16, 64};
    private static final int CARD_W = 220;
    private static final int CARD_H = 58;
    private static final Identifier CART = Identifier.of("aetherium",
            "textures/gui/commerce/cart_ornament.png");
    private static final String[] CATEGORY_IDS = {
            "TODO", "BLOQUES", "DECORACION", "COMIDA", "ARMADURA",
            "HERRAMIENTAS", "COMBATE", "REDSTONE", "TRANSPORTE"
    };
    private static final String[] CATEGORY_LABELS = {
            "Todo", "Bloques", "Decoración", "Comida", "Armadura",
            "Herramientas", "Combate", "Redstone", "Transporte"
    };

    private int amount;
    private int localPage;
    private String category = "TODO";
    private String group = "";

    ShopScreen(Screen parent) {
        super(parent, "shop", "Tienda general");
    }

    private static void send(net.minecraft.network.packet.CustomPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    private static ItemStack stack(String material) {
        Identifier id = Identifier.tryParse(material.toLowerCase(Locale.ROOT));
        if (id == null) return ItemStack.EMPTY;
        var item = Registries.ITEM.get(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private int categoryRows() {
        return width < 620 ? 2 : 1;
    }

    private int categoryTop() {
        return 48;
    }

    private int contentTop() {
        return categoryTop() + categoryRows() * 22 + 8;
    }

    private int columns() {
        return Math.max(1, (width - 20) / (CARD_W + 8));
    }

    private int rows() {
        return Math.max(1, (height - contentTop() - 66) / (CARD_H + 6));
    }

    private int perPage() {
        return columns() * rows();
    }

    private int localPages(GameData.Shop data) {
        return Math.max(1, (data.items().size() + perPage() - 1) / perPage());
    }

    private int localPageSpan() {
        return Math.max(1, (60 + perPage() - 1) / perPage());
    }

    private List<GameData.MaterialGroup> orderedGroups(GameData.Shop data) {
        return data.groups().stream().sorted(Comparator.comparingInt(g -> switch (g.id()) {
            case "MADERA" -> 0;
            case "PIEDRA" -> 1;
            case "BAMBU" -> 2;
            case "METALES" -> 3;
            default -> 4;
        })).toList();
    }

    private void sendPage(int serverPage) {
        sendPage(serverPage, 0);
    }

    private void sendPage(int serverPage, int nextLocalPage) {
        GameData.Shop data = GameData.shop;
        if (data == null) return;
        localPage = Math.max(0, nextLocalPage);
        send(new GamePayloads.ShopRequest(data.shop() + "|" + serverPage + "|" + category + "|" + group));
    }

    private void sendShop(String shopId) {
        localPage = 0;
        send(new GamePayloads.ShopRequest(shopId + "|0|" + category + "|" + group));
        clearAndInit();
    }

    private void chooseCategory(String next) {
        category = next;
        group = "";
        sendPage(0);
        clearAndInit();
    }

    private void chooseGroup(String next) {
        group = next;
        sendPage(0);
        clearAndInit();
    }

    @Override
    protected void init() {
        GameData.Shop data = GameData.shop;
        if (data != null) {
            int shopCount = Math.min(data.shops().size(), 6);
            for (int i = 0; i < shopCount; i++) {
                GameData.Entry shop = data.shops().get(i);
                ButtonWidget tab = ButtonWidget.builder(Text.literal(shop.name()), b -> sendShop(shop.id()))
                        .dimensions(10 + i * 84, 25, 80, 18).build();
                tab.active = !shop.id().equals(data.shop());
                addDrawableChild(tab);
            }
        }

        int categoryRows = categoryRows();
        int gap = 4;
        int categoryColumns = categoryRows == 1 ? CATEGORY_IDS.length : 5;
        int buttonWidth = Math.max(42, (width - 20 - gap * (categoryColumns - 1)) / categoryColumns);
        for (int i = 0; i < CATEGORY_IDS.length; i++) {
            int row = i / categoryColumns;
            int col = i % categoryColumns;
            String id = CATEGORY_IDS[i];
            String label = width < 620 && i == 5 ? "Herram." :
                    width < 620 && i == 2 ? "Decor." :
                    width < 620 && i == 7 ? "Redst." :
                    width < 620 && i == 8 ? "Transp." :
                    width < 620 && i == 4 ? "Armad." : CATEGORY_LABELS[i];
            ButtonWidget tab = ButtonWidget.builder(Text.literal(label), b -> chooseCategory(id))
                    .dimensions(10 + col * (buttonWidth + gap), categoryTop() + row * 22,
                            buttonWidth, 18).build();
            tab.active = !category.equals(id);
            addDrawableChild(tab);
        }

        int top = contentTop();
        if (data != null && category.equals("TODO") && group.isBlank()) {
            int groupCols = Math.max(1, Math.min(3, (width - 24) / 150));
            int groupW = Math.min(210, (width - 20 - (groupCols - 1) * 8) / groupCols);
            List<GameData.MaterialGroup> ordered = orderedGroups(data);
            for (int i = 0; i < ordered.size(); i++) {
                GameData.MaterialGroup material = ordered.get(i);
                int x = 10 + (i % groupCols) * (groupW + 8);
                int y = top + (i / groupCols) * 58;
                addDrawableChild(ButtonWidget.builder(Text.empty(), b -> chooseGroup(material.id()))
                        .dimensions(x, y, groupW, 50).build());
            }
        } else if (data != null) {
            int pages = localPages(data);
            localPage = Math.min(localPage, pages - 1);
            int start = localPage * perPage();
            int end = Math.min(data.items().size(), start + perPage());
            for (int i = start; i < end; i++) {
                GameData.Item item = data.items().get(i);
                int n = i - start;
                int x = 10 + (n % columns()) * (CARD_W + 8);
                int y = top + (n / columns()) * (CARD_H + 6);
                ItemStack itemStack = stack(item.material());
                int quantity = Math.min(AMOUNTS[amount], Math.max(1, itemStack.getMaxCount()));
                int buyX = x + CARD_W - 104;
                int buyY = y + 36;
                ButtonWidget buy = ButtonWidget.builder(Text.empty(), b ->
                                send(new GamePayloads.ShopBuy(data.shop() + "|" + item.material() + "|" + quantity)))
                        .dimensions(buyX, buyY, 100, 18).build();
                buy.active = item.stock() >= quantity && item.price() > 0;
                addDrawableChild(buy);
            }
        }

        boolean hasPrevious = data != null && (localPage > 0 || data.page() > 0);
        boolean hasNext = data != null && (category.equals("TODO") && group.isBlank()
                ? false : localPage + 1 < localPages(data) || data.page() + 1 < data.pages());
        ButtonWidget previous = ButtonWidget.builder(Text.literal("Anterior"), b -> {
            GameData.Shop current = GameData.shop;
            if (current == null) return;
            if (localPage > 0) {
                localPage--;
                clearAndInit();
            } else if (current.page() > 0) sendPage(current.page() - 1, localPageSpan() - 1);
        }).dimensions(10, height - 28, 76, 20).build();
        previous.active = hasPrevious;
        addDrawableChild(previous);

        ButtonWidget next = ButtonWidget.builder(Text.literal("Siguiente"), b -> {
            GameData.Shop current = GameData.shop;
            if (current == null) return;
            if (localPage + 1 < localPages(current)) {
                localPage++;
                clearAndInit();
            } else if (current.page() + 1 < current.pages()) sendPage(current.page() + 1, 0);
        }).dimensions(92, height - 28, 82, 20).build();
        next.active = hasNext;
        addDrawableChild(next);

        addDrawableChild(ButtonWidget.builder(Text.literal("Cantidad: " + AMOUNTS[amount]), b -> {
            amount = (amount + 1) % AMOUNTS.length;
            clearAndInit();
        }).dimensions(180, height - 28, 92, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reclamar"),
                b -> send(new GamePayloads.ShopBuy("reclamar"))).dimensions(278, height - 28, 70, 20).build());
        addFooter();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        GameData.Shop data = GameData.shop;
        super.render(context, mouseX, mouseY, delta);
        int currentPage = data == null ? 0 : data.page();
        int serverPages = data == null ? 1 : data.pages();
        int pageSpan = localPageSpan();
        int visibleLocalPages = data == null || (category.equals("TODO") && group.isBlank()) ? 1 : localPages(data);
        int displayPage = (category.equals("TODO") && group.isBlank()) ? 1 : currentPage * pageSpan + localPage + 1;
        int displayPages = (category.equals("TODO") && group.isBlank()) ? 1
                : Math.max(1, (serverPages - 1) * pageSpan + visibleLocalPages);
        context.drawCenteredTextWithShadow(textRenderer, "Página " + displayPage + " / " + displayPages,
                width / 2, height - 22, 0xFFE7C978);

        if (data == null) {
            context.drawTextWithShadow(textRenderer, "Cargando tienda...", 10, contentTop() + 8, 0xFFAAA4C0);
            return;
        }
        if (!data.message().isBlank()) {
            context.drawTextWithShadow(textRenderer, data.message(), 10, contentTop() + 8, 0xFFFFB070);
        }

        int top = contentTop();
        if (category.equals("TODO") && group.isBlank()) {
            int groupCols = Math.max(1, Math.min(3, (width - 24) / 150));
            int groupW = Math.min(210, (width - 20 - (groupCols - 1) * 8) / groupCols);
            List<GameData.MaterialGroup> ordered = orderedGroups(data);
            for (int i = 0; i < ordered.size(); i++) {
                GameData.MaterialGroup material = ordered.get(i);
                int x = 10 + (i % groupCols) * (groupW + 8);
                int y = top + (i / groupCols) * 58;
                ItemStack icon = stack(material.icon());
                if (!icon.isEmpty()) context.drawItem(icon, x + 9, y + 13);
                context.drawTextWithShadow(textRenderer, material.name(), x + 34, y + 12, 0xFFF4ECFF);
                context.drawTextWithShadow(textRenderer, material.count() + " materiales", x + 34, y + 27, 0xFFE7C978);
            }
        } else {
            int start = localPage * perPage();
            int end = Math.min(data.items().size(), start + perPage());
            for (int i = start; i < end; i++) {
                GameData.Item item = data.items().get(i);
                int n = i - start;
                int x = 10 + (n % columns()) * (CARD_W + 8);
                int y = top + (n / columns()) * (CARD_H + 6);
                context.fill(x, y, x + CARD_W, y + CARD_H, 0xDD2A1538);
                context.drawBorder(x, y, CARD_W, CARD_H, 0xFF6D3B8F);
                ItemStack itemStack = stack(item.material());
                if (!itemStack.isEmpty()) context.drawItem(itemStack, x + 5, y + 6);
                String name = itemStack.isEmpty() ? item.material() : itemStack.getName().getString();
                context.drawTextWithShadow(textRenderer,
                        textRenderer.trimToWidth(name, CARD_W - 38), x + 29, y + 7, 0xFFF4ECFF);
                context.drawTextWithShadow(textRenderer, item.price() + " AC", x + 29, y + 24, 0xFFF4C14B);
                String stock = item.stock() == Long.MAX_VALUE ? "Stock ∞" : "Stock " + item.stock();
                context.drawTextWithShadow(textRenderer, stock, x + 112, y + 24, 0xFFB9A3CC);

                int buyX = x + CARD_W - 104;
                int buyY = y + 36;
                context.drawTexture(RenderLayer::getGuiTextured, CART, buyX + 5, buyY + 3,
                        0, 0, 12, 12, 1024, 1024, 1024, 1024);
                int buyQuantity = Math.min(AMOUNTS[amount], Math.max(1, itemStack.getMaxCount()));
                context.drawTextWithShadow(textRenderer, "Comprar " + buyQuantity,
                        buyX + 22, buyY + 5, 0xFFFFE7B0);
                if (mouseX >= x + 29 && mouseX <= x + CARD_W - 8 && mouseY >= y + 5 && mouseY <= y + 21) {
                    context.drawTooltip(textRenderer, Text.literal(name), mouseX, mouseY);
                }
            }
        }
    }
}
