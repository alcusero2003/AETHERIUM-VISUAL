package com.aetherium.visual.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Base de las pantallas que se redibujan cuando llegan datos del servidor. */
abstract class DataScreen extends Screen {
    protected final Screen parent;
    private final String section;

    DataScreen(Screen parent, String section, String title) {
        super(Component.literal(title));
        this.parent = parent;
        this.section = section;
    }

    /** Nombre de la ilustración de fondo, o null para usar el fondo de la Biblioteca. */
    protected String artwork() {
        return null;
    }

    void refresh() {
        rebuildWidgets();
    }

    /** "Volver" y, si el servidor configuró botones para la sección, "Más opciones". */
    protected void addFooter() {
        addRenderableWidget(Button.builder(Component.literal("Volver"), b -> minecraft.gui.setScreen(parent))
                .bounds(width - 110, height - 28, 96, 20).build());
        if (!DynamicUiConfig.section(section).isEmpty()) {
            addRenderableWidget(Button.builder(Component.literal("Más opciones"),
                            b -> minecraft.gui.setScreen(new MenuSectionScreen(this, section, title.getString(), null)))
                    .bounds(width - 200, height - 28, 86, 20).build());
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        if (artwork() == null) {
            VisualAppearance.drawBackground(context, width, height);
            context.fill(0, 0, width, height, 0xB3090B15);
        } else {
            VisualAppearance.drawArt(context, artwork(), width, height);
            context.fill(0, 0, width, height, 0x66090B15);
        }
        BorderStyle.draw(context, 0, 0, width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);
        context.centeredText(font, title.getString().toUpperCase(), width / 2, 10,
                VisualAppearance.accent());
    }

    protected int paragraph(GuiGraphicsExtractor context, String text, int x, int y, int wrap, int color) {
        for (var line : font.split(Component.literal(text), wrap)) {
            context.text(font, line, x, y, color);
            y += 10;
        }
        return y;
    }

    @Override public boolean isPauseScreen() { return false; }
}
