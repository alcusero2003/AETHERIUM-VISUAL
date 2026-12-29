package com.aetherium.auth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Zona clicable sobre un botón ya dibujado en la imagen: no pinta ningún botón encima. */
final class Hotspot extends AbstractButton {
    private final Runnable action;

    Hotspot(int x, int y, int width, int height, String label, Runnable action) {
        super(x, y, width, height, Component.literal(label));
        this.action = action;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        // Solo un brillo suave al pasar el ratón o seleccionar con el teclado.
        if (isHovered() || isFocused()) graphics.fill(getX(), getY(), getX() + width, getY() + height, 0x30FFFFFF);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
