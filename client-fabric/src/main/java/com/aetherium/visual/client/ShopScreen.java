package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Tienda filtrada y paginada en Paper; precios, stock y compras siguen siendo del servidor. */
public final class ShopScreen extends DataScreen {
    private static final int[] AMOUNTS = {1, 8, 16, 64};
    private static final int CARD_W = 220;
    private static final int CARD_H = 58;
    private static final Identifier CART = Identifier.fromNamespaceAndPath("aetherium",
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

    @Override
    protected String artwork() {
        return "shop";
    }

    private static void send(net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    private static ItemStack stack(String material) {
        Identifier id = Identifier.tryParse(material.toLowerCase(Locale.ROOT));
        if (id == null) return ItemStack.EMPTY;
        var item = BuiltInRegistries.ITEM.getValue(id);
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
        rebuildWidgets();
    }

    private void chooseCategory(String next) {
        category = next;
        group = "";
        sendPage(0);
        rebuildWidgets();
    }

    private void chooseGroup(String next) {
        group = next;
        sendPage(0);
        rebuildWidgets();
    }

    @Override
    protected void init() {
        GameData.Shop data = GameData.shop;
        if (data != null) {
            int shopCount = Math.min(data.shops().size(), 6);
            for (int i = 0; i < shopCount; i++) {
                GameData.Entry shop = data.shops().get(i);
                SkinButton tab = SkinButton.builder(Component.literal(shop.name()), b -> sendShop(shop.id()))
                        .bounds(10 + i * 84, 25, 80, 18).build();
                tab.active = !shop.id().equals(data.shop());
                addRenderableWidget(tab);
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
            SkinButton tab = SkinButton.builder(Component.literal(label), b -> chooseCategory(id))
                    .bounds(10 + col * (buttonWidth + gap), categoryTop() + row * 22,
                            buttonWidth, 18).build();
            tab.active = !category.equals(id);
            addRenderableWidget(tab);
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
                addRenderableWidget(SkinButton.builder(Component.empty(), b -> chooseGroup(material.id()))
                        .bounds(x, y, groupW, 50).build());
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
                int quantity = Math.min(AMOUNTS[amount], Math.max(1, itemStack.getMaxStackSize()));
                int buyX = x + CARD_W - 104;
                int buyY = y + 36;
                SkinButton buy = SkinButton.builder(Component.empty(), b -> {
                                Sounds.play("ui.buy");
                                send(new GamePayloads.ShopBuy(data.shop() + "|" + item.material() + "|" + quantity));
                        })
                        .bounds(buyX, buyY, 100, 18).build();
                buy.active = item.stock() >= quantity && item.price() > 0;
                addRenderableWidget(buy);
            }
        }

        // En ventanas angostas la fila de abajo se compacta para no quedar tapada por "Volver".
        boolean compact = footerLeft() < 360;
        int previousW = compact ? 24 : 76;
        int nextW = compact ? 24 : 82;
        int amountW = compact ? 44 : 92;
        int claimW = compact ? 60 : 70;
        int nextX = 10 + previousW + 4;
        int amountX = nextX + nextW + 4;
        int claimX = amountX + amountW + 4;

        boolean hasPrevious = data != null && (localPage > 0 || data.page() > 0);
        boolean hasNext = data != null && (category.equals("TODO") && group.isBlank()
                ? false : localPage + 1 < localPages(data) || data.page() + 1 < data.pages());
        SkinButton previous = SkinButton.builder(Component.literal(compact ? "<" : "Anterior"), b -> {
            GameData.Shop current = GameData.shop;
            if (current == null) return;
            if (localPage > 0) {
                localPage--;
                rebuildWidgets();
            } else if (current.page() > 0) sendPage(current.page() - 1, localPageSpan() - 1);
        }).bounds(10, height - 28, previousW, 20).build();
        previous.active = hasPrevious;
        addRenderableWidget(previous);

        SkinButton next = SkinButton.builder(Component.literal(compact ? ">" : "Siguiente"), b -> {
            GameData.Shop current = GameData.shop;
            if (current == null) return;
            if (localPage + 1 < localPages(current)) {
                localPage++;
                rebuildWidgets();
            } else if (current.page() + 1 < current.pages()) sendPage(current.page() + 1, 0);
        }).bounds(nextX, height - 28, nextW, 20).build();
        next.active = hasNext;
        addRenderableWidget(next);

        addRenderableWidget(SkinButton.builder(Component.literal((compact ? "x" : "Cantidad: ") + AMOUNTS[amount]), b -> {
            amount = (amount + 1) % AMOUNTS.length;
            rebuildWidgets();
        }).bounds(amountX, height - 28, amountW, 20).build());
        addRenderableWidget(SkinButton.builder(Component.literal("Reclamar"),
                b -> {
                    Sounds.play("ui.buy");
                    send(new GamePayloads.ShopBuy("reclamar"));
                }).bounds(claimX, height - 28, claimW, 20).build());
        addFooter();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        GameData.Shop data = GameData.shop;
        super.extractRenderState(context);
        int currentPage = data == null ? 0 : data.page();
        int serverPages = data == null ? 1 : data.pages();
        int pageSpan = localPageSpan();
        int visibleLocalPages = data == null || (category.equals("TODO") && group.isBlank()) ? 1 : localPages(data);
        int displayPage = (category.equals("TODO") && group.isBlank()) ? 1 : currentPage * pageSpan + localPage + 1;
        int displayPages = (category.equals("TODO") && group.isBlank()) ? 1
                : Math.max(1, (serverPages - 1) * pageSpan + visibleLocalPages);
        context.centeredText(font, "Página " + displayPage + " / " + displayPages,
                width / 2, width < 800 ? height - 40 : height - 22, 0xFFE7C978);

        if (data == null) {
            context.text(font, waitingText("Cargando tienda...",
                    ClientPlayNetworking.canSend(GamePayloads.ShopRequest.ID)), 10, contentTop() + 8, 0xFFAAA4C0);
            return;
        }
        stopWaiting();
        if (!data.message().isBlank()) {
            context.text(font, data.message(), 10, contentTop() + 8, 0xFFFFB070);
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
                if (!icon.isEmpty()) context.item(icon, x + 9, y + 13);
                context.text(font, material.name(), x + 34, y + 12, 0xFFF4ECFF);
                context.text(font, material.count() + " materiales", x + 34, y + 27, 0xFFE7C978);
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
                context.outline(x, y, CARD_W, CARD_H, 0xFF6D3B8F);
                ItemStack itemStack = stack(item.material());
                if (!itemStack.isEmpty()) context.item(itemStack, x + 5, y + 6);
                String name = itemStack.isEmpty() ? item.material() : itemStack.getHoverName().getString();
                context.text(font,
                        font.plainSubstrByWidth(name, CARD_W - 38), x + 29, y + 7, 0xFFF4ECFF);
                context.text(font, item.price() + " AC", x + 29, y + 24, 0xFFF4C14B);
                String stock = item.stock() == Long.MAX_VALUE ? "Stock ∞" : "Stock " + item.stock();
                context.text(font, stock, x + 112, y + 24, 0xFFB9A3CC);

                int buyX = x + CARD_W - 104;
                int buyY = y + 36;
                context.blit(GuiPipeline.TEXTURED, CART, buyX + 5, buyY + 3,
                        0, 0, 12, 12, 1024, 1024, 1024, 1024);
                int buyQuantity = Math.min(AMOUNTS[amount], Math.max(1, itemStack.getMaxStackSize()));
                context.text(font, "Comprar " + buyQuantity,
                        buyX + 22, buyY + 5, 0xFFFFE7B0);
                if (mouseX >= x + 29 && mouseX <= x + CARD_W - 8 && mouseY >= y + 5 && mouseY <= y + 21) {
                    context.setTooltipForNextFrame(font, Component.literal(name), mouseX, mouseY);
                }
            }
        }
    }
}
