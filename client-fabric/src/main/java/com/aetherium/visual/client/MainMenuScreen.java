package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

public final class MainMenuScreen extends Screen {
    private static final int GOLD = 0xFFE7C978;
    private static final int PALE = 0xFFF0ECFA;
    private static final int MUTED = 0xFFB9B4CA;
    private static final int PANEL = 0xE8101424;
    private static final int INNER = 0xC91A1B32;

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

    public MainMenuScreen() { super(Text.literal("AETHERIUM")); }

    @Override
    protected void init() {
        clearChildren();
        int margin = Math.max(10, width / 100);
        int outerW = width - margin * 2;
        int outerH = height - margin * 2;
        int leftW = Math.max(190, Math.min(outerW / 3, 330));
        int gap = Math.max(12, width / 90);
        int rightX = margin + leftW + gap;
        int rightW = outerW - leftW - gap;

        addDrawableChild(ButtonWidget.builder(Text.literal("⚙  Ajustes visuales"), b ->
                client.setScreen(new VisualLibraryScreen(this)))
                .dimensions(rightX + rightW - 154, margin + 12, 142, 25).build());

        int columns = rightW >= 900 ? 4 : rightW >= 560 ? 3 : 2;
        int gridX = rightX + 10;
        int gridY = margin + 88;
        int gridW = rightW - 20;
        int gapX = 9;
        int gapY = 9;
        int cardW = (gridW - (columns - 1) * gapX) / columns;
        int availableH = outerH - 112;
        int rows = (int) Math.ceil(ENTRIES.size() / (double) columns);
        int cardH = Math.max(48, Math.min(82, (availableH - (rows - 1) * gapY) / rows));

        for (int i = 0; i < ENTRIES.size(); i++) {
            Entry entry = ENTRIES.get(i);
            int x = gridX + (i % columns) * (cardW + gapX);
            int y = gridY + (i / columns) * (cardH + gapY);
            addDrawableChild(ButtonWidget.builder(Text.literal(icon(entry.id()) + "  " + entry.label()), b ->
                    client.setScreen(new MenuSectionScreen(this, entry.label(), entry.target())))
                    .dimensions(x, y, cardW, cardH).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Cerrar"), b -> close())
                .dimensions(rightX + rightW - 88, margin + outerH - 30, 78, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int margin = Math.max(10, width / 100);
        int outerW = width - margin * 2;
        int outerH = height - margin * 2;
        int leftW = Math.max(190, Math.min(outerW / 3, 330));
        int gap = Math.max(12, width / 90);
        int rightX = margin + leftW + gap;
        int rightW = outerW - leftW - gap;

        drawPanel(context, margin, margin, leftW, outerH);
        drawPanel(context, rightX, margin, rightW, outerH);
        context.drawCenteredTextWithShadow(textRenderer, "༺ A E T H E R I U M ༻",
                rightX + rightW / 2, margin + 18, 0xFFE8D8FF);
        context.drawCenteredTextWithShadow(textRenderer, "EL MUNDO DECIDIRÁ QUÉ HACER CONTIGO",
                rightX + rightW / 2, margin + 39, GOLD);
        context.drawCenteredTextWithShadow(textRenderer, "SELECCIONA UNA SECCIÓN",
                rightX + rightW / 2, margin + 62, MUTED);

        context.drawCenteredTextWithShadow(textRenderer, "PERFIL DEL AVENTURERO",
                margin + leftW / 2, margin + 18, GOLD);
        if (client != null && client.player != null) {
            int modelSize = Math.min(outerH / 2, leftW - 34);
            int centerX = margin + leftW / 2;
            int modelBottom = margin + Math.min(outerH - 180, outerH / 2 + 90);
            int modelTop = modelBottom - modelSize;
            // Renderiza el skin y la armadura reales del jugador conectado.
            InventoryScreen.drawEntity(context, centerX - modelSize / 2, modelTop,
                    centerX + modelSize / 2, modelBottom, modelSize / 2,
                    0.0F, 0.0F, 0.0F, client.player);
            context.drawCenteredTextWithShadow(textRenderer, client.player.getName().getString(),
                    centerX, modelBottom + 8, PALE);
        } else {
            context.drawCenteredTextWithShadow(textRenderer, "Aventurero",
                    margin + leftW / 2, margin + outerH / 2, PALE);
        }

        int infoY = margin + outerH - 154;
        String[] info = {"Raza  ·  Sin asignar", "Clase  ·  Sin asignar",
                "Rango  ·  F", "Clan  ·  Ninguno", "Dinero  ·  0 AC",
                "Título  ·  Ninguno", "Pacto  ·  Ninguno"};
        for (String line : info) {
            context.drawTextWithShadow(textRenderer, line, margin + 20, infoY, MUTED);
            infoY += 17;
        }
        context.drawCenteredTextWithShadow(textRenderer, "AETHERIUM  •  1.21.4",
                margin + leftW / 2, margin + outerH - 24, 0xFF85809B);
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawPanel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, PANEL);
        context.fill(x, y, x + w, y + 2, VisualAppearance.accent());
        context.fill(x, y + h - 2, x + w, y + h, 0xFF6E5C91);
        context.fill(x, y, x + 2, y + h, 0xFF6E5C91);
        context.fill(x + w - 2, y, x + w, y + h, 0xFF6E5C91);
        context.fill(x + 5, y + 5, x + w - 5, y + h - 5, INNER);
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

    @Override public boolean shouldPause() { return false; }
}
