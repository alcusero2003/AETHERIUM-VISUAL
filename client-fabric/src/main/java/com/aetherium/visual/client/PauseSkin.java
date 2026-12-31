package com.aetherium.visual.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import java.util.ArrayList;
import java.util.List;

/**
 * Viste los botones del menú de Esc con el marco del "Volver". Los botones siguen siendo los de
 * Minecraft (misma acción, teclado y avisos): solo se ocultan y se pinta el marco encima.
 * Los botones pequeños con icono se dejan como están.
 */
final class PauseSkin {
    private PauseSkin() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof PauseScreen)) return;
            List<AbstractWidget> skinned = new ArrayList<>();
            for (AbstractWidget widget : Screens.getWidgets(screen)) {
                // Los de icono son cuadrados; "Desconectarse" es de otro tipo, así que se mira la forma.
                if (widget instanceof AbstractButton && widget.getWidth() > widget.getHeight() * 2
                        && !widget.getMessage().getString().isEmpty()) {
                    widget.setAlpha(0.0F);
                    skinned.add(widget);
                }
            }
            ScreenEvents.afterExtract(screen).register((current, context) -> {
                for (AbstractWidget widget : skinned) {
                    if (widget.isVisible()) SkinButton.draw(context, widget, back(widget));
                }
            });
        });
    }

    private static boolean back(AbstractWidget widget) {
        return widget.getMessage().getContents() instanceof TranslatableContents text
                && text.getKey().equals("menu.returnToGame");
    }
}
