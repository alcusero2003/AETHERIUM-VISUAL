package com.aetherium.visual.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Marco del "Volver" en los botones y barras del menú de Esc y de todo lo que se abre desde él.
 * La pantalla de título, el inventario y el resto del juego no cambian. Los botones cuadrados con
 * icono se dejan como están.
 */
public final class PauseSkin {
    /** Verdadero desde que se abre el menú de Esc hasta que se vuelve al juego. */
    private static boolean fromPause;

    private PauseSkin() {}

    static void register() {
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            if (screen instanceof PauseScreen) fromPause = true;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.gui.screen() == null || client.level == null) fromPause = false;
        });
    }

    private static boolean on() {
        return fromPause && Minecraft.getInstance().level != null;
    }

    public static boolean button(GuiGraphicsExtractor context, AbstractButton button) {
        if (!on() || button.getWidth() < button.getHeight() * 2) return false;
        boolean hover = button.active && (button.isHovered() || button.isFocused());
        SkinButton.plate(context, button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                button.active, hover);
        if (button.getMessage().getContents() instanceof TranslatableContents text
                && text.getKey().equals("menu.returnToGame")) {
            int textWidth = Minecraft.getInstance().font.width(button.getMessage());
            SkinButton.arrow(context, button.getX() + (button.getWidth() - textWidth) / 2 - 14,
                    button.getY() + (button.getHeight() - 8) / 2);
        }
        return true;
    }

    public static boolean track(GuiGraphicsExtractor context, AbstractSliderButton slider) {
        if (!on()) return false;
        SkinButton.plate(context, slider.getX(), slider.getY(), slider.getWidth(), slider.getHeight(),
                slider.active, false);
        return true;
    }

    public static boolean handle(GuiGraphicsExtractor context, int x, int y, int width, int height) {
        if (!on()) return false;
        context.fill(x + 1, y + 2, x + width - 1, y + height - 2, 0xFFE0AE48);
        context.fill(x + 2, y + 3, x + width - 2, y + height - 3, 0xFF7A3FA8);
        return true;
    }
}
