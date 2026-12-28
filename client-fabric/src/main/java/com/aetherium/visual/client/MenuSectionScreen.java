package com.aetherium.visual.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MenuSectionScreen extends Screen {
    private final Screen parent;
    private final String section;
    private final String target;

    public MenuSectionScreen(Screen parent, String section, String target) {
        super(Component.literal(section));
        this.parent = parent;
        this.section = section;
        this.target = target == null ? "" : target;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Volver"), b -> minecraft.setScreen(parent))
                .bounds(width / 2 - 48, height - 48, 96, 22).build());
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int w = Math.min(width - 40, 520);
        int x = (width - w) / 2;
        int y = (height - 220) / 2;
        context.fill(x, y, x + w, y + 220, 0xEE101426);
        context.fill(x, y, x + w, y + 2, VisualAppearance.accent());
        context.drawCenteredString(font, section.toUpperCase(), width / 2, y + 24, VisualAppearance.accent());
        context.drawCenteredString(font, "Módulo: " + (target.isBlank() ? "AETHERIUM" : target),
                width / 2, y + 62, 0xFFE7E2F2);
        context.drawCenteredString(font, "Esta sección está preparada para conectarse con su módulo.",
                width / 2, y + 100, 0xFFB0AFC1);
        context.drawCenteredString(font, "El servidor conserva la autoridad sobre los datos y acciones.",
                width / 2, y + 120, 0xFF85869A);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean isPauseScreen() { return false; }
}
