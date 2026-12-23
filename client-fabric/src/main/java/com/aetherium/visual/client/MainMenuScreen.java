package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

public final class MainMenuScreen extends Screen {
    private static final int GOLD = 0xFFE7C978;
    private static final int PALE = 0xFFF0ECFA;
    private static final int PANEL = 0x66101424;
    private static final int INNER = 0x4D15182A;

    private static final int GRID_TOP = 112;
    private static final int GRID_BOTTOM_GAP = 42;
    private static final int CARD_HEIGHT = 76;
    private static final int GAP_X = 14;
    private static final int GAP_Y = 12;

    // Medidas de cada marco, como fracción de su imagen:
    // centro X, centro Y y radio (sobre el ancho) del retrato, inicio X del texto, centro Y de la 1.ª y 7.ª fila.
    private static final float[][] FRAME_LAYOUT = {
            {.26F, .59F, .15F, .50F, .503F, .823F}, {.31F, .58F, .18F, .58F, .461F, .843F},
            {.31F, .60F, .18F, .57F, .438F, .838F}, {.28F, .59F, .17F, .54F, .440F, .837F},
            {.29F, .54F, .15F, .55F, .440F, .815F}, {.29F, .59F, .16F, .53F, .510F, .866F},
            {.28F, .59F, .165F, .53F, .477F, .864F}, {.27F, .57F, .18F, .54F, .435F, .861F},
            {.29F, .45F, .19F, .60F, .315F, .799F}, {.28F, .43F, .19F, .59F, .288F, .771F},
            {.28F, .44F, .18F, .56F, .287F, .755F}, {.26F, .43F, .17F, .58F, .260F, .715F}
    };

    private record Entry(String id, String label, String description, String target) {}

    private static final List<Entry> ENTRIES = List.of(
            new Entry("profile", "Perfil", "Tu aventurero", "player.profile"),
            new Entry("inventory", "Inventario", "Objetos y equipo", "player.inventory"),
            new Entry("races", "Razas", "Linajes", "player.races"),
            new Entry("classes", "Clases", "Roles de combate", "player.classes"),
            new Entry("skills", "Habilidades", "Técnicas y magia", "player.skills"),
            new Entry("missions", "Misiones", "Encargos", "player.missions"),
            new Entry("clans", "Clanes", "Clanes y gremios", "player.clans"),
            new Entry("ranks", "Rangos", "Rango de aventurero", "player.ranks"),
            new Entry("forge", "Forja", "Mejora tu equipo", "module.forge"),
            new Entry("bestiary", "Bestiario", "Criaturas", "player.bestiary"),
            new Entry("mounts", "Monturas", "Compañeros de viaje", "player.mounts"),
            new Entry("shop", "Tienda", "Tienda general", "module.economy.shop"),
            new Entry("auction", "Subasta", "Mercado de jugadores", "module.economy.auction"),
            new Entry("npc", "NPC", "Personajes del mundo", "module.npc"),
            new Entry("settings", "Ajustes", "Personaliza tu interfaz", "player.settings"),
            new Entry("worlds", "Mundos", "Explora AETHERIUM", "module.worlds"),
            new Entry("divinities", "Divinidades", "Dioses y pactos", "module.divinities")
    );

    /** Botones enviados por el servidor; si no hay, las 17 secciones base. */
    private static List<Entry> entries() {
        List<DynamicUiConfig.MenuButton> remote = DynamicUiConfig.mainMenu();
        if (remote.isEmpty()) return ENTRIES;
        List<Entry> result = new ArrayList<>();
        for (DynamicUiConfig.MenuButton button : remote) {
            result.add(new Entry(button.id(), button.label(), "", button.target()));
        }
        // Ajustes abre la Biblioteca Visual: nunca debe quedar inaccesible.
        if (result.stream().noneMatch(entry -> entry.id().equals("settings"))) {
            result.add(new Entry("settings", "Ajustes", "", "player.settings"));
        }
        return result;
    }

    private final List<ButtonWidget> menuButtons = new ArrayList<>();
    private ButtonWidget closeButton;
    private int scrollOffset;
    private int maxScroll;
    private int gridLeft;
    private int gridRight;
    private int gridTop;
    private int gridBottom;
    private int leftWidth;
    private int rightX;
    private int rightWidth;
    private int margin;

    public MainMenuScreen() {
        super(Text.literal("AETHERIUM"));
    }

    @Override
    protected void init() {
        clearChildren();
        menuButtons.clear();

        margin = 0;
        leftWidth = Math.max(230, Math.min(width * (VisualAppearance.frame < 0 ? 34 : 40) / 100, 520));
        rightX = leftWidth;
        rightWidth = width - rightX;

        gridLeft = rightX + 22;
        gridRight = width - 22;
        gridTop = GRID_TOP;
        gridBottom = height - GRID_BOTTOM_GAP;
        int gridWidth = gridRight - gridLeft;
        int cardWidth = (gridWidth - GAP_X) / 2;
        List<Entry> entries = entries();
        int rows = (int) Math.ceil(entries.size() / 2.0);
        int contentHeight = rows * CARD_HEIGHT + (rows - 1) * GAP_Y;
        maxScroll = Math.max(0, contentHeight - (gridBottom - gridTop));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            int x = gridLeft + (i % 2) * (cardWidth + GAP_X);
            int y = gridTop + (i / 2) * (CARD_HEIGHT + GAP_Y) - scrollOffset;
            ButtonWidget button = ButtonWidget.builder(
                    Text.literal(icon(entry.id()) + "   " + entry.label()),
                    b -> {
                        if (entry.id().equals("settings")) {
                            client.setScreen(new VisualLibraryScreen(this));
                        } else {
                            client.setScreen(new MenuSectionScreen(this, entry.label(), entry.target()));
                        }
                    }).dimensions(x, y, cardWidth, CARD_HEIGHT).build();
            button.visible = y + CARD_HEIGHT > gridTop && y < gridBottom;
            menuButtons.add(button);
            addDrawableChild(button);
        }

        closeButton = ButtonWidget.builder(Text.literal("Cerrar"), b -> close())
                .dimensions(width - 112, height - 34, 94, 22).build();
        addDrawableChild(closeButton);
    }

    private void updateButtonPositions() {
        int cardWidth = (gridRight - gridLeft - GAP_X) / 2;
        for (int i = 0; i < menuButtons.size(); i++) {
            ButtonWidget button = menuButtons.get(i);
            int x = gridLeft + (i % 2) * (cardWidth + GAP_X);
            int y = gridTop + (i / 2) * (CARD_HEIGHT + GAP_Y) - scrollOffset;
            button.setX(x);
            button.setY(y);
            button.visible = y + CARD_HEIGHT > gridTop && y < gridBottom;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX < gridLeft || mouseX > gridRight || mouseY < gridTop || mouseY > gridBottom || maxScroll <= 0) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        int previous = scrollOffset;
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(verticalAmount) * 48));
        if (previous != scrollOffset) {
            updateButtonPositions();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Sin desenfoque: el fondo elegido debe verse nítido detrás de paneles translúcidos.
        VisualAppearance.drawBackground(context, width, height);
        context.fill(0, 0, width, height, 0x33090B15);
        drawPanel(context, 0, 0, leftWidth, height);
        drawPanel(context, rightX, 0, rightWidth, height);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(textRenderer, "༺ A E T H E R I U M ༻",
                rightX + rightWidth / 2, 20, 0xFFE8D8FF);
        context.drawCenteredTextWithShadow(textRenderer, "EL MUNDO DECIDIRÁ QUÉ HACER CONTIGO",
                rightX + rightWidth / 2, 45, GOLD);
        context.drawCenteredTextWithShadow(textRenderer, "SELECCIONA UNA SECCIÓN",
                rightX + rightWidth / 2, 76, PALE);

        context.enableScissor(gridLeft, gridTop, gridRight, gridBottom);
        for (ButtonWidget button : menuButtons) button.render(context, mouseX, mouseY, delta);
        context.disableScissor();
        if (closeButton != null) closeButton.render(context, mouseX, mouseY, delta);

        drawProfile(context, mouseX, mouseY);

        if (maxScroll > 0) {
            int trackX = gridRight - 5;
            int trackTop = gridTop;
            int trackBottom = gridBottom;
            int trackHeight = trackBottom - trackTop;
            int thumbHeight = Math.max(32, trackHeight * trackHeight / (trackHeight + maxScroll));
            int thumbY = trackTop + (trackHeight - thumbHeight) * scrollOffset / maxScroll;
            context.fill(trackX, trackTop, trackX + 3, trackBottom, 0x665D5875);
            context.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, GOLD);
        }
    }

    private void drawProfile(DrawContext context, int mouseX, int mouseY) {
        context.drawCenteredTextWithShadow(textRenderer, "PERFIL DEL AVENTURERO",
                leftWidth / 2, 22, GOLD);
        if (VisualAppearance.frame < 0) drawPlainProfile(context, mouseX, mouseY);
        else drawFramedProfile(context, mouseX, mouseY);
    }

    private void drawFramedProfile(DrawContext context, int mouseX, int mouseY) {
        int index = VisualAppearance.frame;
        float[] layout = FRAME_LAYOUT[index];
        int sourceHeight = VisualAppearance.frameTextureHeight(index);
        int frameWidth = leftWidth - 12;
        int frameHeight = frameWidth * sourceHeight / 900;
        if (frameHeight > height - 90) {
            frameHeight = height - 90;
            frameWidth = frameHeight * 900 / sourceHeight;
        }
        int frameX = (leftWidth - frameWidth) / 2;
        int frameY = Math.max(40, (height - frameHeight) / 2 - 10);
        context.drawTexture(RenderLayer::getGuiTextured, VisualAppearance.frameTexture(index),
                frameX, frameY, 0.0F, 0.0F, frameWidth, frameHeight,
                900, sourceHeight, 900, sourceHeight);

        int centerX = frameX + Math.round(frameWidth * layout[0]);
        int centerY = frameY + Math.round(frameHeight * layout[1]);
        int radius = Math.round(frameWidth * layout[2]);
        drawPlatform(context, centerX, centerY + radius * 3 / 4, radius * 3 / 4);
        PortraitDecoration.draw(context, centerX, centerY, centerY - radius * 18 / 25, radius);
        if (client != null && client.player != null) {
            InventoryScreen.drawEntity(context, centerX - radius, centerY - radius,
                    centerX + radius, centerY + radius, radius * 4 / 5,
                    0.0625F, mouseX, mouseY, client.player);
        }

        // Orden de los iconos dibujados en los marcos; el 12 los tiene distintos.
        String[] info = index == 11
                ? new String[]{"Rango F", "Sin raza", "Sin clase", "Sin título", "Sin clan", "Sin pacto", "0 AC"}
                : new String[]{"Rango F", "Sin título", "Sin clase", "Sin clan", "Sin pacto", "0 AC", "Sin raza"};
        float step = (layout[5] - layout[4]) * frameHeight / 6.0F;
        float scale = Math.max(0.6F, Math.min(1.5F, step / 11.0F));
        float textX = frameX + frameWidth * layout[3];
        for (int i = 0; i < info.length; i++) {
            float textY = frameY + frameHeight * layout[4] + step * i - 4 * scale;
            context.getMatrices().push();
            context.getMatrices().translate(textX, textY, 0);
            context.getMatrices().scale(scale, scale, 1);
            context.drawTextWithShadow(textRenderer, info[i], 0, 0, PALE);
            context.getMatrices().pop();
        }
        context.drawCenteredTextWithShadow(textRenderer, playerName(),
                leftWidth / 2, Math.min(height - 16, frameY + frameHeight + 4), PALE);
    }

    private void drawPlainProfile(DrawContext context, int mouseX, int mouseY) {
        int modelSize = Math.max(120, Math.min(height / 3, leftWidth - 72));
        int centerX = leftWidth / 2;
        int modelBottom = Math.min(height - 150, Math.max(modelSize + 46, height * 48 / 100));
        int modelTop = modelBottom - modelSize;
        drawPlatform(context, centerX, modelBottom - 6, Math.min(leftWidth / 2 - 24, modelSize / 2));
        int centerY = modelTop + modelSize / 2;
        PortraitDecoration.draw(context, centerX, centerY, centerY - modelSize * 9 / 20, modelSize / 2);
        if (client != null && client.player != null) {
            InventoryScreen.drawEntity(context, centerX - modelSize / 2, modelTop,
                    centerX + modelSize / 2, modelBottom, modelSize / 2,
                    0.0625F, mouseX, mouseY, client.player);
        }
        context.drawCenteredTextWithShadow(textRenderer, playerName(), centerX, modelBottom + 12, PALE);

        int infoY = modelBottom + 30;
        int step = Math.max(10, Math.min(16, (height - infoY - 8) / 7));
        String[] info = {"Raza · Sin asignar", "Clase · Sin asignar", "Rango · F",
                "Clan · Ninguno", "Dinero · 0 AC", "Título · Ninguno", "Pacto · Ninguno"};
        for (String line : info) {
            context.drawTextWithShadow(textRenderer, line, 16, infoY, PALE);
            infoY += step;
        }
    }

    private String playerName() {
        return client != null && client.player != null ? client.player.getName().getString() : "Aventurero";
    }

    /** Plataforma luminosa con partículas doradas bajo el personaje. */
    private void drawPlatform(DrawContext context, int centerX, int centerY, int radius) {
        double time = Util.getMeasuringTimeMs() / 1000.0;
        int rgb = VisualAppearance.accent() & 0x00FFFFFF;
        int pulse = (int) (10 * Math.sin(time * 2.0));

        // Elipses superpuestas: cada capa más pequeña y más opaca.
        for (int layer = 0; layer < 4; layer++) {
            int layerWidth = radius - layer * radius / 5;
            int layerHeight = Math.max(2, radius / 6 - layer * radius / 30);
            int color = ((24 + layer * 20 + pulse) << 24) | rgb;
            for (int dy = -layerHeight; dy <= layerHeight; dy++) {
                double ratio = dy / (double) (layerHeight + 1);
                int half = (int) (layerWidth * Math.sqrt(1.0 - ratio * ratio));
                context.fill(centerX - half, centerY + dy, centerX + half, centerY + dy + 1, color);
            }
        }

        // Partículas que orbitan la plataforma y suben suavemente.
        for (int i = 0; i < 14; i++) {
            double angle = time * 0.5 + i * (Math.PI * 2.0 / 14);
            double rise = (time * 0.35 + i * 0.37) % 1.0;
            int x = centerX + (int) (Math.cos(angle) * radius * (i % 3 == 0 ? 0.8 : 1.1));
            int y = centerY + (int) (Math.sin(angle) * radius / 5.0) - (int) (rise * radius / 2.0);
            int alpha = (int) (230 * (1.0 - rise)) + 25;
            int size = i % 4 == 0 ? 3 : 2;
            context.fill(x, y, x + size, y + size, (alpha << 24) | 0xF2CF7A);
        }
    }

    private void drawPanel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, PANEL);
        context.fill(x, y, x + w, y + 3, VisualAppearance.accent());
        context.fill(x, y + h - 3, x + w, y + h, 0xFF6E5C91);
        context.fill(x, y, x + 3, y + h, 0xFF6E5C91);
        context.fill(x + w - 3, y, x + w, y + h, 0xFF6E5C91);
        context.fill(x + 7, y + 7, x + w - 7, y + h - 7, INNER);
    }

    private String icon(String id) {
        return switch (id) {
            case "profile" -> "◈";
            case "inventory" -> "▣";
            case "races" -> "✧";
            case "classes" -> "⚔";
            case "skills" -> "✦";
            case "missions" -> "⚑";
            case "clans" -> "♜";
            case "ranks" -> "★";
            case "forge" -> "⚒";
            case "bestiary" -> "♞";
            case "mounts" -> "♘";
            case "shop" -> "◇";
            case "auction" -> "⚖";
            case "npc" -> "♟";
            case "settings" -> "⚙";
            case "worlds" -> "◎";
            default -> "☼";
        };
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
