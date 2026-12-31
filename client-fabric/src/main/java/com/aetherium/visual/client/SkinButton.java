package com.aetherium.visual.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;

/**
 * Botón de AETHERIUM con el marco del "Volver" del inicio de sesión. Reemplaza a los botones grises
 * en las pantallas del mod y en los menús de Esc (ver PauseSkin).
 */
final class SkinButton extends AbstractButton {
    private static final Identifier PLATE = texture("plate");
    private static final Identifier HOVER = texture("plate_hover");
    private static final Identifier OFF = texture("plate_off");
    private static final Identifier ARROW = texture("arrow");
    // La textura tiene 82x55: 33 px de cada extremo y 16 px centrales que se estiran.
    private static final int TEX_W = 82;
    private static final int TEX_H = 55;
    private static final int CAP = 33;

    private final Consumer<SkinButton> action;

    private SkinButton(int x, int y, int width, int height, Component label, Consumer<SkinButton> action) {
        super(x, y, width, height, label);
        this.action = action;
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("aetherium", "textures/gui/button/" + name + ".png");
    }

    static Builder builder(Component label, Consumer<SkinButton> action) {
        return new Builder(label, action);
    }

    static final class Builder {
        private final Component label;
        private final Consumer<SkinButton> action;
        private int x;
        private int y;
        private int width = 150;
        private int height = 20;

        private Builder(Component label, Consumer<SkinButton> action) {
            this.label = label;
            this.action = action;
        }

        Builder bounds(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            return this;
        }

        SkinButton build() {
            return new SkinButton(x, y, width, height, label, action);
        }
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.accept(this);
    }

    private static void slice(GuiGraphicsExtractor context, Identifier plate, int x, int y, int w, int height,
                              int u, int region) {
        context.blit(GuiPipeline.TEXTURED, plate, x, y, u, 0.0F, w, height, region, TEX_H, TEX_W, TEX_H);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        draw(context, this, getMessage().getString().startsWith("Volver"));
    }

    /** Pinta el marco y el texto sobre el rectángulo de un botón, sea del mod o de Minecraft. */
    static void draw(GuiGraphicsExtractor context, AbstractWidget button, boolean back) {
        int x = button.getX();
        int y = button.getY();
        int width = button.getWidth();
        int height = button.getHeight();
        boolean active = button.active;
        boolean hover = active && (button.isHovered() || button.isFocused());
        int cap = plate(context, x, y, width, height, active, hover);

        var font = Minecraft.getInstance().font;
        String text = button.getMessage().getString();
        int arrowW = back && width >= 50 ? Math.round(height * 0.5F) : 0;
        int gap = arrowW > 0 ? 4 : 0;
        int room = Math.max(6, width - Math.max(2, cap) - arrowW - gap);
        int textW = font.width(text);
        float scale = textW > room ? room / (float) textW : 1.0F;
        float total = arrowW + gap + textW * scale;
        float left = x + (width - total) / 2.0F;
        if (arrowW > 0) {
            int arrowH = Math.round(arrowW * 30 / 36.0F);
            context.blit(GuiPipeline.TEXTURED, ARROW, Math.round(left), y + (height - arrowH) / 2,
                    0.0F, 0.0F, arrowW, arrowH, 36, 30, 36, 30);
        }
        var pose = context.pose();
        pose.pushMatrix();
        pose.translate(left + arrowW + gap, y + (height - 8 * scale) / 2.0F);
        pose.scale(scale, scale);
        context.text(font, button.getMessage(), 0, 0, !active ? 0xFF9A94AC : hover ? 0xFFFFE7B0 : 0xFFFFFFFF);
        pose.popMatrix();
    }

    /** Solo el marco. Devuelve el ancho de los extremos. */
    static int plate(GuiGraphicsExtractor context, int x, int y, int width, int height, boolean active, boolean hover) {
        Identifier plate = !active ? OFF : hover ? HOVER : PLATE;
        // En botones angostos los extremos se achican para que el texto se lea.
        int cap = Math.min(Math.max(4, width / 6), Math.max(1, Math.round(CAP * height / (float) TEX_H)));
        slice(context, plate, x, y, cap, height, 0, CAP);
        if (width > cap * 2) slice(context, plate, x + cap, y, width - cap * 2, height, CAP, TEX_W - CAP * 2);
        slice(context, plate, x + width - cap, y, cap, height, TEX_W - CAP, CAP);
        return cap;
    }

    static void arrow(GuiGraphicsExtractor context, int x, int y) {
        context.blit(GuiPipeline.TEXTURED, ARROW, x, y, 0.0F, 0.0F, 10, 8, 36, 30, 36, 30);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {
        defaultButtonNarrationText(builder);
    }
}
