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
    // Los nombres largos se presentan en dos renglones para que no se junten en ventanas 4:3.
    private static final String[] LABELS = {"Tienda general", "Casa de\nsubastas", "Mercado de\njugadores"};
    private static final String[] HELP = {
            "Tienda: elige una categoría o busca un objeto. Selecciona una cantidad (1, 8, 16 o 64), pulsa Comprar y usa Reclamar para recibirlo.",
            "Subastas: sostén el objeto en la mano, indica el precio inicial y una duración de 1 a 168 horas, y publícalo. Para comprar, puja al menos el mínimo. Reclama los objetos pendientes.",
            "Mercado: sostén un objeto, pon su precio total y publícalo. Compra las ofertas de otros jugadores y usa Reclamar para recibir lo comprado o cancelado."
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

    @Override
    protected String artwork() {
        return "commerce";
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
                () -> minecraft.gui.setScreen(new AuctionScreen(this)));
        addImageButton(startX + (iconSize + gap) * 2, MARKET,
                () -> minecraft.gui.setScreen(new PlayerMarketScreen(this)));
        addFooter();
    }

    private void addImageButton(int x, Identifier image, Runnable action) {
        addRenderableWidget(new AbstractButton(x, iconTop, iconSize, iconSize, Component.empty()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor context) {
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
        // Con AetheriumEconomy se muestra su catálogo completo; si no, las tiendas de CONTROL.
        if (ClientPlayNetworking.canSend(GamePayloads.ShopRequest.ID)) {
            ClientPlayNetworking.send(new GamePayloads.ShopRequest("aetherium:vanilla|0|TODO|"));
        }
        if (EconomyClient.hasCatalog()) {
            EconomyClient.requestCatalog();
            minecraft.gui.setScreen(new CatalogScreen(this));
            return;
        }
        // Se abre igual: la tienda explica si el servidor no la ofrece.
        minecraft.gui.setScreen(new ShopScreen(this));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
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
            String[] labelLines = LABELS[i].split("\\n");
            int labelY = iconTop + iconSize + 5;
            for (int line = 0; line < labelLines.length; line++) {
                context.centeredText(font, labelLines[line], x + iconSize / 2,
                        labelY + line * 9, 0xFFF4ECFF);
            }
        }

        int panelX = 18;
        int panelWidth = width - 36;
        context.fill(panelX, panelTop, panelX + panelWidth, panelTop + panelHeight, 0xDD2A1538);
        context.outline(panelX, panelTop, panelWidth, panelHeight, 0xFFE0AE48);

        // La diosa va siempre dentro del cuadro, a la derecha, con el tamaño que permita su alto.
        int artSize = Math.min(164, panelHeight - 6);
        int textWidth = panelWidth - artSize - 36;
        String heading = hovered < 0 ? "GUÍA DE COMERCIO" : LABELS[hovered].replace("\n", " ").toUpperCase();
        String help = hovered < 0
                ? "Elige una sección. Pasa el cursor sobre cada emblema para consultar cómo funciona."
                : HELP[hovered];
        context.centeredText(font, heading, panelX + 14 + textWidth / 2, panelTop + 7, 0xFFF4C14B);
        int textX = panelX + 14;
        int textY = panelTop + 20;
        for (var line : font.split(Component.literal(help), textWidth)) {
            if (textY + 9 > panelTop + panelHeight - 1) break;
            context.text(font, line, textX, textY, 0xFFF4ECFF);
            textY += 9;
        }

        int artX = panelX + panelWidth - artSize - 10;
        int artY = panelTop + (panelHeight - artSize) / 2;
        context.blit(GuiPipeline.TEXTURED, GODDESS, artX, artY,
                0, 0, artSize, artSize, artSize, artSize);
    }
}
