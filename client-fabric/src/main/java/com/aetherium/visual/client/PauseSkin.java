package com.aetherium.visual.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Marco del "Volver" en los botones y barras, y fondo de la interfaz, en el menú de Esc y en todo
 * lo que se abre desde él. La pantalla de título, el inventario y el resto del juego no cambian. Los botones cuadrados con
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

    /** Margen para que el tirador quede dentro del hueco del marco y no asome por las puntas. */
    private static int inset(AbstractSliderButton slider) {
        int cap = Math.min(Math.max(4, slider.getWidth() / 6),
                Math.max(1, Math.round(33 * slider.getHeight() / 55.0F)));
        return Math.max(2, cap * 3 / 4);
    }

    public static boolean handle(GuiGraphicsExtractor context, AbstractSliderButton slider, int x) {
        if (!on()) return false;
        int inset = inset(slider);
        // Vanilla mueve un tirador de 8 px por todo el ancho; aquí se lleva al hueco interior.
        float ratio = (x - slider.getX()) / (float) Math.max(1, slider.getWidth() - 8);
        int left = slider.getX() + inset + Math.round(ratio * (slider.getWidth() - 2 * inset - 6));
        int top = slider.getY() + 4;
        int bottom = slider.getY() + slider.getHeight() - 4;
        context.fill(left, top, left + 6, bottom, 0xFFE0AE48);
        context.fill(left + 1, top + 1, left + 5, bottom - 1, 0xFF7A3FA8);
        return true;
    }

    /** El clic y el arrastre usan el mismo recorrido que el tirador dibujado. */
    public static int trackX(AbstractSliderButton slider) {
        return on() ? slider.getX() + inset(slider) - 1 : slider.getX();
    }

    public static int trackWidth(AbstractSliderButton slider) {
        return on() ? slider.getWidth() - 2 * inset(slider) + 2 : slider.getWidth();
    }

    /** Fondo elegido en la Biblioteca Visual detrás del menú de Esc y de sus submenús. */
    public static boolean background(GuiGraphicsExtractor context, Screen screen) {
        // F3+Esc pausa sin menú: ahí se sigue viendo el juego.
        if (!on() || screen instanceof PauseScreen pause && !pause.showsPauseMenu()) return false;
        VisualAppearance.drawBackground(context, screen.width, screen.height);
        context.fill(0, 0, screen.width, screen.height, 0x66090B15);
        BorderStyle.draw(context, 0, 0, screen.width, screen.height);
        return true;
    }
}
