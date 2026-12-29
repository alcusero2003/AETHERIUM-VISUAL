package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Centro visual de Comercio. La economía y todas las operaciones siguen siendo autoridad del servidor. */
public final class CommerceScreen extends DataScreen {
    private static final Identifier STORE = texture("general_store");
    private static final Identifier AUCTION = texture("auction_house");
    private static final Identifier MARKET = texture("player_market");
    private static final Identifier GODDESS = texture("commerce_goddess");
    private static final Identifier FRAME = texture("commerce_frame");
    private static final String[] LABELS = {"Tienda general", "Casa de subastas", "Mercado de jugadores"};
    private static final String[] HELP = {
            "Tienda: elige una categoría y un material. Selecciona una cantidad (1, 8, 16 o 64) y pulsa Comprar. Usa Reclamar para recibir entregas pendientes.",
            "Subastas: sostén el objeto en la mano, indica el precio inicial y una duración de 1 a 168 horas, y publícalo. Para comprar, puja al menos el mínimo. Reclama los objetos pendientes.",
            "Mercado de jugadores: Próximamente. Aquí aparecerán las ofertas publicadas por otros aventureros."
    };

    private int hovered = -1;
    private int iconSize;
    private int iconTop;
    private int panelTop;
    private int panelHeight;

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("aetherium", "textures/gui/commerce/" + name + ".png");
    }

    CommerceScreen(Screen parent) {
        super(parent, "commerce", "Comercio");
    }

    private void layout() {
        iconSize = Math.min(140, Math.max(72, (width - 100) / 4));
        iconTop = Math.max(28, height / 9);
        panelTop = iconTop + iconSize + 40;
        panelHeight = Math.max(58, height - panelTop - 38);
    }

    @Override
    protected void init() {
        layout();
        int gap = Math.min(36, Math.max(12, (width - 3 * iconSize) / 4));
        int startX = (width - (iconSize * 3 + gap * 2)) / 2;
        addImageButton(startX, STORE, this::openShop);
        addImageButton(startX + iconSize + gap, AUCTION,
                () -> minecraft.setScreen(new AuctionScreen(this)));
        addImageButton(startX + (iconSize + gap) * 2, MARKET,
                () -> minecraft.setScreen(new MenuSectionScreen(this, "market", "Mercado de jugadores", null)));
        addFooter();
    }

    private void addImageButton(int x, Identifier image, Runnable action) {
        addRenderableWidget(new AbstractButton(x, iconTop, iconSize, iconSize, Component.empty()) {
            @Override
            protected void extractWidgetRenderState(GuiGraphicsExtractor context) {
                int mouseX = context.mouseX();
                int mouseY = context.mouseY();
                float delta = context.partialTicks();
                context.blit(RenderPipelines.GUI_TEXTURED, image, getX(), getY(),
                        0, 0, getWidth(), getHeight(), 1024, 1024, 1024, 1024);
                if (isHovered()) {
                    context.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x33F4C14B);
                }
            }

            @Override
            public void onPress() {
                action.run();
            }

            @Override
            protected void updateWidgetNarration(NarrationElementOutput builder) {
                builder.add(NarratedElementType.TITLE, getMessage());
            }
        });
    }

    private void openShop() {
        if (ClientPlayNetworking.canSend(GamePayloads.ShopRequest.ID)) {
            ClientPlayNetworking.send(new GamePayloads.ShopRequest("aetherium:vanilla|0|TODO|"));
            minecraft.setScreen(new ShopScreen(this));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        layout();
        super.extractRenderState(context);

        int gap = Math.min(36, Math.max(12, (width - 3 * iconSize) / 4));
        int startX = (width - (iconSize * 3 + gap * 2)) / 2;
        hovered = -1;
        for (int i = 0; i < 3; i++) {
            int x = startX + i * (iconSize + gap);
            if (mouseX >= x && mouseX <= x + iconSize && mouseY >= iconTop && mouseY <= iconTop + iconSize) {
                hovered = i;
            }
            context.centeredText(font, LABELS[i], x + iconSize / 2,
                    iconTop + iconSize + 7, 0xFFF4ECFF);
        }

        int panelX = 18;
        int panelWidth = width - 36;
        context.fill(panelX, panelTop, panelX + panelWidth, panelTop + panelHeight, 0xDD2A1538);
        context.outline(panelX, panelTop, panelWidth, panelHeight, 0xFFE0AE48);

        boolean showArtwork = width >= 620 && height >= 330;
        int textWidth = showArtwork ? panelWidth - 205 : panelWidth - 28;
        String heading = hovered < 0 ? "GUÍA DE COMERCIO" : LABELS[hovered].toUpperCase();
        String help = hovered < 0
                ? "Elige una sección. Pasa el cursor sobre cada emblema para consultar cómo funciona."
                : HELP[hovered];
        context.centeredText(font, heading,
                panelX + (showArtwork ? textWidth / 2 + 8 : panelWidth / 2), panelTop + 9, 0xFFF4C14B);
        int textX = panelX + 14;
        int textY = panelTop + 27;
        for (var line : font.split(Component.literal(help), Math.max(90, textWidth - 24))) {
            if (textY + 9 > panelTop + panelHeight - 5) break;
            context.text(font, line, textX, textY, 0xFFF4ECFF);
            textY += 10;
        }

        if (showArtwork) {
            int artSize = Math.min(164, panelHeight - 14);
            int artX = panelX + panelWidth - artSize - 14;
            int artY = panelTop + (panelHeight - artSize) / 2;
            context.blit(RenderPipelines.GUI_TEXTURED, GODDESS, artX, artY,
                    0, 0, artSize, artSize, 1024, 1024, 1024, 1024);
            drawFrame(context);
        }
    }

    /** Las esquinas conservan su proporción; solo se estiran las tiras del borde. */
    private void drawFrame(GuiGraphicsExtractor context) {
        int edge = 42;
        int source = 144;
        int w = width;
        int h = height;
        context.blit(RenderPipelines.GUI_TEXTURED, FRAME, 0, 0,
                0, 0, edge, edge, 1024, 1024, source, source);
        context.blit(RenderPipelines.GUI_TEXTURED, FRAME, w - edge, 0,
                1024 - source, 0, edge, edge, 1024, 1024, source, source);
        context.blit(RenderPipelines.GUI_TEXTURED, FRAME, 0, h - edge,
                0, 1024 - source, edge, edge, 1024, 1024, source, source);
        context.blit(RenderPipelines.GUI_TEXTURED, FRAME, w - edge, h - edge,
                1024 - source, 1024 - source, edge, edge, 1024, 1024, source, source);
        context.blit(RenderPipelines.GUI_TEXTURED, FRAME, edge, 0,
                source, 0, w - edge * 2, edge, 1024, 1024, 1024 - source * 2, source);
        context.blit(RenderPipelines.GUI_TEXTURED, FRAME, edge, h - edge,
                source, 1024 - source, w - edge * 2, edge, 1024, 1024, 1024 - source * 2, source);
        context.blit(RenderPipelines.GUI_TEXTURED, FRAME, 0, edge,
                0, source, edge, h - edge * 2, 1024, 1024, source, 1024 - source * 2);
        context.blit(RenderPipelines.GUI_TEXTURED, FRAME, w - edge, edge,
                1024 - source, source, edge, h - edge * 2, 1024, 1024, source, 1024 - source * 2);
    }
}
