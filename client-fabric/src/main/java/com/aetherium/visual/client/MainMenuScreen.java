package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class MainMenuScreen extends Screen {
    public MainMenuScreen() { super(Text.literal("AETHERIUM")); }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = height / 2 - 72;
        String[] sections = {"Perfil", "Inventario", "Razas", "Clases", "Habilidades",
                "Misiones", "Clanes", "Facciones", "Rangos", "Forja", "Bestiario",
                "Monturas", "Comercio", "Mundo", "Dioses", "Ajustes"};
        for (int i = 0; i < sections.length; i++) {
            String section = sections[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(section),
                    button -> playerMessage(section))
                    .dimensions(cx - 210 + (i % 4) * 106, y + (i / 4) * 30, 100, 24).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Cerrar"), button -> close())
                .dimensions(cx - 50, y + 132, 100, 24).build());
    }

    private void playerMessage(String section) {
        if (client != null && client.player != null)
            client.player.sendMessage(Text.literal("AETHERIUM: " + section + " se conectará con su módulo."), false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "༺ A E T H E R I U M ༻",
                width / 2, height / 2 - 105, 0xD8B7FF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}