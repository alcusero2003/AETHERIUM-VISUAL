package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class MenuSectionScreen extends Screen {
    private final Screen parent;
    private final String section;
    private final String target;
    private final Identifier icon;

    /** icon puede ser null en los botones sin imagen propia. */
    public MenuSectionScreen(Screen parent, String section, String target, Identifier icon) {
        super(Text.literal(section));
        this.parent = parent;
        this.section = section;
        this.target = target == null ? "" : target;
        this.icon = icon;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Volver"), b -> client.setScreen(parent))
                .dimensions(width / 2 - 48, height - 48, 96, 22).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        VisualAppearance.drawBackground(context, width, height);
        int w = Math.min(width - 40, 420);
        int x = (width - w) / 2;
        int y = (height - 220) / 2;
        context.fill(x, y, x + w, y + 220, 0xD9101426);
        context.fill(x, y, x + w, y + 2, VisualAppearance.accent());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int y = (height - 220) / 2;
        if (icon != null) {
            context.drawTexture(RenderLayer::getGuiTextured, icon, width / 2 - 40, y + 12,
                    0.0F, 0.0F, 80, 80, 128, 128, 128, 128);
        }
        context.drawCenteredTextWithShadow(textRenderer, section.toUpperCase(), width / 2, y + 102, VisualAppearance.accent());
        context.drawCenteredTextWithShadow(textRenderer, "Próximamente", width / 2, y + 130, 0xFFE7E2F2);
        context.drawCenteredTextWithShadow(textRenderer, "Módulo: " + (target.isBlank() ? "AETHERIUM" : target),
                width / 2, y + 150, 0xFF85869A);
    }

    @Override public boolean shouldPause() { return false; }
}
