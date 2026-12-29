package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;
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
    private int column;

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("aetherium", "textures/gui/commerce/" + name + ".png");
    }

    CommerceScreen(Screen parent) {
        super(parent, "commerce", "Comercio");
    }

    /**
     * El marco es una sola ilustración estirada a toda la pantalla, así que el contenido se coloca
     * en proporción a ella para no taparse con los estandartes, el puesto ni el cofre.
     */
    private void layout() {
        column = width * 54 / 100 / 3;
        iconSize = Math.max(32, Math.min(Math.min(140, height * 19 / 100), column - 6));
        iconTop = height * 24 / 100;
        panelTop = iconTop + iconSize + 24;
        panelHeight = Math.max(40, height * 74 / 100 - panelTop);
    }

    private int iconX(int index) {
        return width / 2 + (index - 1) * column - iconSize / 2;
    }

    @Override
    protected void init() {
        layout();
        addImageButton(iconX(0), STORE, this::openShop);
        addImageButton(iconX(1), AUCTION,
                () -> minecraft.gui.setScreen(new AuctionScreen(this)));
        addImageButton(iconX(2), MARKET,
                () -> minecraft.gui.setScreen(new MenuSectionScreen(this, "market", "Mercado de jugadores", null)));
        addCenteredFooter(height * 755 / 1000);
    }

    private void addImageButton(int x, Identifier image, Runnable action) {
        addRenderableWidget(new AbstractButton(x, iconTop, iconSize, iconSize, Component.empty()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor context) {
                int mouseX = context.mouseX();
                int mouseY = context.mouseY();
                float delta = context.partialTicks();
                context.blit(GuiPipeline.TEXTURED, image, getX(), getY(),
                        0, 0, getWidth(), getHeight(), 1024, 1024, 1024, 1024);
                if (isHovered()) {
                    context.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x33F4C14B);
                }
            }

            @Override
            public void onPress(InputWithModifiers input) {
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
            minecraft.gui.setScreen(new ShopScreen(this));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        layout();
        super.extractRenderState(context);

        hovered = -1;
        for (int i = 0; i < 3; i++) {
            int x = iconX(i);
            if (mouseX >= x && mouseX <= x + iconSize && mouseY >= iconTop && mouseY <= iconTop + iconSize) {
                hovered = i;
            }
            int labelY = iconTop + iconSize + 3;
            for (var line : font.split(Component.literal(LABELS[i]), column - 2)) {
                context.centeredText(font, line, x + iconSize / 2, labelY, 0xFFF4ECFF);
                labelY += 9;
            }
        }

        int panelX = width / 5;
        int panelWidth = width - panelX * 2;

        boolean showArtwork = width >= 620 && height >= 330;
        int artSize = showArtwork ? Math.min(164, panelHeight - 8) : 0;
        int textWidth = panelWidth - 16 - (showArtwork ? artSize + 8 : 0);
        String heading = hovered < 0 ? "GUÍA DE COMERCIO" : LABELS[hovered].toUpperCase();
        String help = hovered < 0
                ? "Elige una sección. Pasa el cursor sobre cada emblema para consultar cómo funciona."
                : HELP[hovered];
        var lines = font.split(Component.literal(help), Math.max(90, textWidth));
        // Si la explicación no cabe, el panel crece hacia arriba (sobre los rótulos, no sobre los emblemas).
        int top = Math.max(iconTop + iconSize + 2,
                Math.min(panelTop, panelTop + panelHeight - (19 + lines.size() * 9)));
        int boxHeight = panelTop + panelHeight - top;
        context.fill(panelX, top, panelX + panelWidth, top + boxHeight, top < panelTop ? 0xFF2A1538 : 0xDD2A1538);
        context.outline(panelX, top, panelWidth, boxHeight, 0xFFE0AE48);
        context.centeredText(font, heading,
                panelX + 8 + textWidth / 2, top + 5, 0xFFF4C14B);
        int textX = panelX + 8;
        int textY = top + 17;
        for (var line : lines) {
            if (textY + 9 > panelTop + panelHeight - 1) break;
            context.text(font, line, textX, textY, 0xFFF4ECFF);
            textY += 9;
        }

        if (showArtwork) {
            int artX = panelX + panelWidth - artSize - 4;
            int artY = panelTop + (panelHeight - artSize) / 2;
            context.blit(GuiPipeline.TEXTURED, GODDESS, artX, artY,
                    0, 0, artSize, artSize, artSize, artSize);
        }
    }

    @Override
    protected int titleY() {
        return height * 18 / 100;
    }

    /** El marco va en el fondo, debajo de botones y texto, y se dibuja una única vez. */
    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        super.extractBackground(context);
        context.blit(GuiPipeline.TEXTURED, FRAME, 0, 0, 0, 0, width, height, width, height);
    }
}
