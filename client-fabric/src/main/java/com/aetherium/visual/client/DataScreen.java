package com.aetherium.visual.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Base de las pantallas que se redibujan cuando llegan datos del servidor. */
abstract class DataScreen extends Screen {
    protected final Screen parent;
    private final String section;

    DataScreen(Screen parent, String section, String title) {
        super(Text.literal(title));
        this.parent = parent;
        this.section = section;
    }

    void refresh() {
        clearAndInit();
    }

    /** "Volver" y, si el servidor configuró botones para la sección, "Más opciones". */
    protected void addFooter() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Volver"), b -> client.setScreen(parent))
                .dimensions(width - 110, height - 28, 96, 20).build());
        if (!DynamicUiConfig.section(section).isEmpty()) {
            addDrawableChild(ButtonWidget.builder(Text.literal("Más opciones"),
                            b -> client.setScreen(new MenuSectionScreen(this, section, title.getString(), null)))
                    .dimensions(width - 200, height - 28, 86, 20).build());
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        VisualAppearance.drawBackground(context, width, height);
        context.fill(0, 0, width, height, 0xB3090B15);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title.getString().toUpperCase(), width / 2, 10,
                VisualAppearance.accent());
    }

    protected int paragraph(DrawContext context, String text, int x, int y, int wrap, int color) {
        for (var line : textRenderer.wrapLines(Text.literal(text), wrap)) {
            context.drawTextWithShadow(textRenderer, line, x, y, color);
            y += 10;
        }
        return y;
    }

    @Override public boolean shouldPause() { return false; }
}
