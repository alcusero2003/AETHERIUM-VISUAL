package com.aetherium.visual.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;

/**
 * Botón de AETHERIUM con el marco del "Volver" del inicio de sesión. Reemplaza a los botones grises
 * solo en las pantallas del mod; los de Minecraft no cambian.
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

    private void slice(GuiGraphicsExtractor context, Identifier plate, int x, int w, int u, int region) {
        context.blit(GuiPipeline.TEXTURED, plate, x, getY(), u, 0.0F, w, height, region, TEX_H, TEX_W, TEX_H);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        boolean hover = active && (isHovered() || isFocused());
        Identifier plate = !active ? OFF : hover ? HOVER : PLATE;
        // En botones angostos los extremos se achican para que el texto se lea.
        int cap = Math.min(Math.max(4, width / 6), Math.max(1, Math.round(CAP * height / (float) TEX_H)));
        slice(context, plate, getX(), cap, 0, CAP);
        if (width > cap * 2) slice(context, plate, getX() + cap, width - cap * 2, CAP, TEX_W - CAP * 2);
        slice(context, plate, getX() + width - cap, cap, TEX_W - CAP, CAP);

        var font = Minecraft.getInstance().font;
        String text = getMessage().getString();
        int arrowW = text.startsWith("Volver") && width >= 50 ? Math.round(height * 0.5F) : 0;
        int gap = arrowW > 0 ? 4 : 0;
        int room = Math.max(6, width - Math.max(2, cap) - arrowW - gap);
        int textW = font.width(text);
        float scale = textW > room ? room / (float) textW : 1.0F;
        float total = arrowW + gap + textW * scale;
        float left = getX() + (width - total) / 2.0F;
        if (arrowW > 0) {
            int arrowH = Math.round(arrowW * 30 / 36.0F);
            context.blit(GuiPipeline.TEXTURED, ARROW, Math.round(left), getY() + (height - arrowH) / 2,
                    0.0F, 0.0F, arrowW, arrowH, 36, 30, 36, 30);
        }
        var pose = context.pose();
        pose.pushMatrix();
        pose.translate(left + arrowW + gap, getY() + (height - 8 * scale) / 2.0F);
        pose.scale(scale, scale);
        context.text(font, getMessage(), 0, 0, !active ? 0xFF9A94AC : hover ? 0xFFFFE7B0 : 0xFFFFFFFF);
        pose.popMatrix();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {
        defaultButtonNarrationText(builder);
    }
}
