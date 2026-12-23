package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class MainMenuScreen extends Screen {
    private static final int GOLD = 0xFFE7C978;
    private static final int PALE = 0xFFF0ECFA;
    private static final int MUTED = 0xFFB9B4CA;
    private static final int PANEL = 0xE6101424;
    private static final int INNER = 0xD915182A;

    private static final int GRID_TOP = 112;
    private static final int GRID_BOTTOM_GAP = 42;
    private static final int CARD_HEIGHT = 76;
    private static final int GAP_X = 14;
    private static final int GAP_Y = 12;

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
        leftWidth = Math.max(230, Math.min(width * 34 / 100, 520));
        rightX = leftWidth;
        rightWidth = width - rightX;

        gridLeft = rightX + 22;
        gridRight = width - 22;
        gridTop = GRID_TOP;
        gridBottom = height - GRID_BOTTOM_GAP;
        int gridWidth = gridRight - gridLeft;
        int cardWidth = (gridWidth - GAP_X) / 2;
        int rows = (int) Math.ceil(ENTRIES.size() / 2.0);
        int contentHeight = rows * CARD_HEIGHT + (rows - 1) * GAP_Y;
        maxScroll = Math.max(0, contentHeight - (gridBottom - gridTop));
        scrollOffset = Math.min(scrollOffset, maxScroll);

        for (int i = 0; i < ENTRIES.size(); i++) {
            Entry entry = ENTRIES.get(i);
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
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.drawTexture(RenderLayer::getGuiTextured, VisualAppearance.backgroundTexture(),
                0, 0, 0.0F, 0.0F, width, height, VisualAppearance.backgroundTextureWidth(), 540);
        context.fill(0, 0, width, height, 0xA5090B15);

        drawPanel(context, 0, 0, leftWidth, height);
        drawPanel(context, rightX, 0, rightWidth, height);

        context.drawCenteredTextWithShadow(textRenderer, "༺ A E T H E R I U M ༻",
                rightX + rightWidth / 2, 20, 0xFFE8D8FF);
        context.drawCenteredTextWithShadow(textRenderer, "EL MUNDO DECIDIRÁ QUÉ HACER CONTIGO",
                rightX + rightWidth / 2, 45, GOLD);
        context.drawCenteredTextWithShadow(textRenderer, "SELECCIONA UNA SECCIÓN",
                rightX + rightWidth / 2, 76, MUTED);

        context.enableScissor(gridLeft, gridTop, gridRight, gridBottom);
        super.render(context, mouseX, mouseY, delta);
        context.disableScissor();
        if (closeButton != null) closeButton.render(context, mouseX, mouseY, delta);

        drawProfile(context);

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

    private void drawProfile(DrawContext context) {
        context.drawCenteredTextWithShadow(textRenderer, "PERFIL DEL AVENTURERO",
                leftWidth / 2, 22, GOLD);

        if (leftWidth >= 340 && height >= 600) {
            int frameX = 8;
            int availableWidth = leftWidth - 16;
            int sourceHeight = VisualAppearance.frameTextureHeight(VisualAppearance.frame);
            int frameWidth = availableWidth;
            int frameHeight = frameWidth * sourceHeight / 900;
            int availableHeight = height - 142;
            if (frameHeight > availableHeight) {
                frameHeight = availableHeight;
                frameWidth = frameHeight * 900 / sourceHeight;
                frameX = (leftWidth - frameWidth) / 2;
            }
            int frameY = 88;
            context.drawTexture(RenderLayer::getGuiTextured, VisualAppearance.frameTexture(),
                    frameX, frameY, 0.0F, 0.0F, frameWidth, frameHeight, 900, sourceHeight);

            int avatarCenterX = frameX + frameWidth * 28 / 100;
            int avatarCenterY = frameY + frameHeight * 52 / 100;
            int avatarSize = Math.max(78, Math.min(142, frameWidth * 28 / 100));
            if (client != null && client.player != null) {
                InventoryScreen.drawEntity(context,
                        avatarCenterX - avatarSize / 2, avatarCenterY - avatarSize / 2,
                        avatarCenterX + avatarSize / 2, avatarCenterY + avatarSize / 2,
                        avatarSize / 2, 0.0F, 0.0F, 0.0F, client.player);
                context.drawCenteredTextWithShadow(textRenderer, client.player.getName().getString(),
                        avatarCenterX, frameY + frameHeight * 78 / 100, PALE);
            } else {
                context.drawCenteredTextWithShadow(textRenderer, "Aventurero",
                        avatarCenterX, avatarCenterY, PALE);
            }

            String[] info = {"Raza · Sin asignar", "Clase · Sin asignar", "Rango · F",
                    "Clan · Ninguno", "Dinero · 0 AC", "Título · Ninguno", "Pacto · Ninguno"};
            int infoX = frameX + frameWidth * 56 / 100;
            int infoY = frameY + frameHeight * 37 / 100;
            int step = Math.max(13, frameHeight * 5 / 100);
            for (String line : info) {
                context.drawTextWithShadow(textRenderer, line, infoX, infoY, MUTED);
                infoY += step;
            }
        } else {
            int modelSize = Math.max(120, Math.min(height / 3, leftWidth - 72));
            int centerX = leftWidth / 2;
            int modelBottom = Math.min(height - 150, Math.max(modelSize + 58, height * 48 / 100));
            int modelTop = modelBottom - modelSize;
            if (client != null && client.player != null) {
                InventoryScreen.drawEntity(context, centerX - modelSize / 2, modelTop,
                        centerX + modelSize / 2, modelBottom, modelSize / 2,
                        0.0F, 0.0F, 0.0F, client.player);
                context.drawCenteredTextWithShadow(textRenderer, client.player.getName().getString(),
                        centerX, modelBottom + 8, PALE);
            }
            int infoY = modelBottom + 34;
            String[] info = {"Raza · Sin asignar", "Clase · Sin asignar", "Rango · F",
                    "Clan · Ninguno", "Dinero · 0 AC", "Título · Ninguno", "Pacto · Ninguno"};
            for (String line : info) {
                context.drawTextWithShadow(textRenderer, line, 16, infoY, MUTED);
                infoY += 16;
            }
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
