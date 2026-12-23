package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

public final class MainMenuScreen extends Screen {
    private static final int GOLD = 0xFFE0C27A;
    private static final int PALE = 0xFFE9E5F5;
    private static final int MUTED = 0xFFAAA9BD;
    private static final int PANEL = 0xE8101424;
    private static final int PANEL_INNER = 0xD8171D31;

    public MainMenuScreen() { super(Text.literal("AETHERIUM")); }

    @Override
    protected void init() {
        clearChildren();
        int outerWidth = Math.min(width - 28, 1000);
        int outerHeight = Math.min(height - 34, 520);
        int left = (width - outerWidth) / 2;
        int top = (height - outerHeight) / 2;
        int profileWidth = Math.max(142, Math.min(184, outerWidth / 5));
        int gap = 12;
        int contentLeft = left + profileWidth + gap;
        int contentWidth = outerWidth - profileWidth - gap;

        addDrawableChild(ButtonWidget.builder(Text.literal("⚙"), b ->
                client.setScreen(new VisualLibraryScreen(this)))
                .dimensions(left + outerWidth - 38, top + 12, 26, 24).build());

        List<DynamicUiConfig.MenuButton> configured = DynamicUiConfig.mainMenu();
        if (configured.isEmpty()) configured = defaultMenu();
        int columns = contentWidth >= 560 ? 4 : 3;
        int buttonGap = 7;
        int buttonWidth = Math.max(86, (contentWidth - 24 - (columns - 1) * buttonGap) / columns);
        int buttonHeight = 38;
        int startX = contentLeft + 12;
        int startY = top + 100;
        for (int i = 0; i < configured.size(); i++) {
            DynamicUiConfig.MenuButton entry = configured.get(i);
            int x = startX + (i % columns) * (buttonWidth + buttonGap);
            int y = startY + (i / columns) * (buttonHeight + 8);
            if (y + buttonHeight > top + outerHeight - 48) break;
            addDrawableChild(ButtonWidget.builder(Text.literal(iconFor(entry.id()) + "  " + entry.label()),
                    b -> client.setScreen(new MenuSectionScreen(this, entry.label(), entry.target())))
                    .dimensions(x, y, buttonWidth, buttonHeight).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Cerrar"), b -> close())
                .dimensions(left + outerWidth - 104, top + outerHeight - 34, 88, 22).build());
    }

    private List<DynamicUiConfig.MenuButton> defaultMenu() {
        String[][] items = {
                {"profile","Perfil","player.profile"},{"inventory","Inventario","player.inventory"},
                {"races","Razas","player.races"},{"classes","Clases","player.classes"},
                {"skills","Habilidades","player.skills"},{"missions","Misiones","player.missions"},
                {"clans","Clanes","player.clans"},{"factions","Facciones","player.factions"},
                {"ranks","Rangos","player.ranks"},{"forge","Forja","module.forge"},
                {"bestiary","Bestiario","player.bestiary"},{"mounts","Monturas","player.mounts"},
                {"trade","Comercio","module.economy.shop"},{"world","Mundo","module.worlds"},
                {"deities","Dioses","module.divinities"},{"settings","Ajustes","player.settings"}
        };
        java.util.ArrayList<DynamicUiConfig.MenuButton> list = new java.util.ArrayList<>();
        for (int i = 0; i < items.length; i++)
            list.add(new DynamicUiConfig.MenuButton(items[i][0], items[i][1], i * 10, "open_screen", items[i][2]));
        return list;
    }

    private String iconFor(String id) {
        String key = id.toLowerCase(java.util.Locale.ROOT);
        if (key.contains("profile")) return "◈";
        if (key.contains("inventory")) return "▣";
        if (key.contains("race")) return "✧";
        if (key.contains("class")) return "⚔";
        if (key.contains("skill")) return "✦";
        if (key.contains("mission")) return "⚑";
        if (key.contains("clan")) return "♜";
        if (key.contains("faction")) return "⚜";
        if (key.contains("rank")) return "★";
        if (key.contains("forge")) return "⚒";
        if (key.contains("bestiary")) return "♞";
        if (key.contains("mount")) return "♘";
        if (key.contains("trade")) return "◇";
        if (key.contains("world")) return "◎";
        if (key.contains("deit")) return "☼";
        return "⚙";
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int outerWidth = Math.min(width - 28, 1000);
        int outerHeight = Math.min(height - 34, 520);
        int left = (width - outerWidth) / 2;
        int top = (height - outerHeight) / 2;
        int profileWidth = Math.max(142, Math.min(184, outerWidth / 5));
        int gap = 12;
        int contentLeft = left + profileWidth + gap;
        int contentWidth = outerWidth - profileWidth - gap;

        panel(context, left, top, outerWidth, outerHeight);
        panel(context, left + 8, top + 8, profileWidth - 4, outerHeight - 16);
        panel(context, contentLeft, top + 8, contentWidth - 8, outerHeight - 16);

        context.drawCenteredTextWithShadow(textRenderer, "༺ A E T H E R I U M ༻",
                contentLeft + contentWidth / 2, top + 22, 0xFFE8D8FF);
        context.drawCenteredTextWithShadow(textRenderer, "EL MUNDO DECIDIRÁ QUÉ HACER CONTIGO",
                contentLeft + contentWidth / 2, top + 40, GOLD);
        context.drawCenteredTextWithShadow(textRenderer, DynamicUiConfig.status(),
                contentLeft + contentWidth / 2, top + 57, MUTED);

        int px = left + 18;
        int pw = profileWidth - 24;
        context.drawCenteredTextWithShadow(textRenderer, "PERFIL DEL AVENTURERO", px + pw / 2, top + 22, GOLD);
        int portraitSize = Math.min(92, pw - 30);
        int portraitX = px + (pw - portraitSize) / 2;
        int portraitY = top + 54;
        ornateFrame(context, portraitX, portraitY, portraitSize, portraitSize);
        context.fill(portraitX + 5, portraitY + 5, portraitX + portraitSize - 5, portraitY + portraitSize - 5, 0xFF25213C);
        context.drawCenteredTextWithShadow(textRenderer, "✦", portraitX + portraitSize / 2,
                portraitY + portraitSize / 2 - 13, 0xFFE7C978);
        context.drawCenteredTextWithShadow(textRenderer, playerName(), px + pw / 2,
                portraitY + portraitSize + 12, PALE);

        int infoY = portraitY + portraitSize + 34;
        String[] info = {"Raza  ·  Sin asignar", "Clase  ·  Sin asignar",
                "Rango  ·  F", "Clan  ·  Ninguno", "Dinero  ·  0 AC",
                "Título  ·  Ninguno", "Pacto  ·  Ninguno"};
        int lineY = infoY;
        for (String line : info) {
            context.drawTextWithShadow(textRenderer, line, px + 4, lineY, MUTED);
            lineY += 19;
        }
        context.drawCenteredTextWithShadow(textRenderer, "AETHERIUM  •  1.21.4",
                px + pw / 2, top + outerHeight - 28, 0xFF777B91);

        context.drawTextWithShadow(textRenderer, "EXPLORAR", contentLeft + 16, top + 82, GOLD);
        super.render(context, mouseX, mouseY, delta);
    }

    private String playerName() {
        return client != null && client.player != null ? client.player.getName().getString() : "Aventurero";
    }

    private void panel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, PANEL);
        context.fill(x, y, x + w, y + 1, VisualAppearance.accent());
        context.fill(x, y + h - 1, x + w, y + h, 0xFF5D5274);
        context.fill(x, y, x + 1, y + h, 0xFF5D5274);
        context.fill(x + w - 1, y, x + w, y + h, 0xFF5D5274);
        context.fill(x + 4, y + 4, x + w - 4, y + h - 4, PANEL_INNER);
    }

    private void ornateFrame(DrawContext context, int x, int y, int w, int h) {
        int metal = switch (VisualAppearance.frame) {
            case 1 -> 0xFFB8C2D4;
            case 2 -> 0xFF79C6D3;
            case 3 -> 0xFF9274C8;
            default -> 0xFFC5A86A;
        };
        context.fill(x, y, x + w, y + h, 0xFF493B2D);
        context.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF241D38);
        context.fill(x + 4, y + 4, x + w - 4, y + h - 4, metal);
        context.fill(x + 6, y + 6, x + w - 6, y + h - 6, 0xFF211C35);
        context.fill(x + 2, y + 2, x + 8, y + 8, metal);
        context.fill(x + w - 8, y + 2, x + w - 2, y + 8, metal);
        context.fill(x + 2, y + h - 8, x + 8, y + h - 2, metal);
        context.fill(x + w - 8, y + h - 8, x + w - 2, y + h - 2, metal);
        String ornament = switch (VisualAppearance.portraitDecoration) {
            case 1 -> "♛";
            case 2 -> "✧";
            case 3 -> "❧";
            case 4 -> "";
            default -> "✦";
        };
        if (!ornament.isEmpty()) context.drawCenteredTextWithShadow(textRenderer, ornament, x + w / 2, y + 8, VisualAppearance.accent());
    }

    @Override public boolean shouldPause() { return false; }
}
