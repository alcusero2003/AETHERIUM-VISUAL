package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

public final class MainMenuScreen extends Screen {
    public MainMenuScreen() { super(Text.literal("AETHERIUM")); }

    @Override
    protected void init() {
        List<DynamicUiConfig.MenuButton> configured = DynamicUiConfig.mainMenu();
        if (configured.isEmpty()) {
            addDefaultButtons();
        } else {
            int columns = Math.max(1, Math.min(4, (width - 40) / 110));
            int buttonWidth = Math.min(106, (width - 40) / columns - 6);
            int rowHeight = 29;
            int totalRows = (configured.size() + columns - 1) / columns;
            int startY = Math.max(52, (height - totalRows * rowHeight) / 2 - 12);
            for (int i = 0; i < configured.size(); i++) {
                DynamicUiConfig.MenuButton entry = configured.get(i);
                int x = (width - (columns * (buttonWidth + 6) - 6)) / 2 + (i % columns) * (buttonWidth + 6);
                int y = startY + (i / columns) * rowHeight;
                addDrawableChild(ButtonWidget.builder(Text.literal(entry.label()),
                        button -> activate(entry))
                        .dimensions(x, y, buttonWidth, 24).build());
            }
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Cerrar"), button -> close())
                .dimensions(width / 2 - 50, height - 34, 100, 22).build());
    }

    private void addDefaultButtons() {
        String[] sections = {"Perfil", "Inventario", "Razas", "Clases", "Habilidades",
                "Misiones", "Clanes", "Facciones", "Rangos", "Forja", "Bestiario",
                "Monturas", "Comercio", "Mundo", "Dioses", "Ajustes"};
        int columns = 4;
        int buttonWidth = 100;
        int startX = width / 2 - 210;
        int startY = height / 2 - 72;
        for (int i = 0; i < sections.length; i++) {
            String section = sections[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(section),
                    button -> showPending(section))
                    .dimensions(startX + (i % columns) * 106, startY + (i / columns) * 30, buttonWidth, 24).build());
        }
    }

    private void activate(DynamicUiConfig.MenuButton entry) {
        if ("open_screen".equals(entry.actionType())) {
            showPending(entry.target().isBlank() ? entry.label() : entry.target());
        } else if ("request_module_view".equals(entry.actionType()) || "send_module_action".equals(entry.actionType())) {
            showPending("Solicitud al módulo: " + entry.target());
        } else {
            showPending(entry.label());
        }
    }

    private void showPending(String target) {
        if (client != null && client.player != null)
            client.player.sendMessage(Text.literal("AETHERIUM: " + target + " está registrado; su pantalla se conectará con el módulo correspondiente."), false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "༺ A E T H E R I U M ༻",
                width / 2, 18, 0xD8B7FF);
        context.drawCenteredTextWithShadow(textRenderer, DynamicUiConfig.status(),
                width / 2, 32, 0xA9A9B8);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}
