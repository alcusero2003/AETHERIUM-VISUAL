package com.aetherium.visual.client.mixin;

import com.aetherium.visual.client.PauseSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Barras deslizantes de los menús de Esc: mismo marco y un tirador dorado. */
@Mixin(AbstractSliderButton.class)
public abstract class AbstractSliderButtonMixin {
    private static final String BLIT = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite("
            + "Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V";

    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = BLIT, ordinal = 0))
    private void aetherium$track(GuiGraphicsExtractor context, GuiPipeline pipeline, Identifier sprite,
                                 int x, int y, int width, int height, int color) {
        if (!PauseSkin.track(context, (AbstractSliderButton) (Object) this)) {
            context.blitSprite(pipeline, sprite, x, y, width, height, color);
        }
    }

    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = BLIT, ordinal = 1))
    private void aetherium$handle(GuiGraphicsExtractor context, GuiPipeline pipeline, Identifier sprite,
                                  int x, int y, int width, int height, int color) {
        if (!PauseSkin.handle(context, (AbstractSliderButton) (Object) this, x)) {
            context.blitSprite(pipeline, sprite, x, y, width, height, color);
        }
    }

    @Redirect(method = "setValueFromMouse", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;getX()I"))
    private int aetherium$trackX(AbstractSliderButton slider) {
        return PauseSkin.trackX(slider);
    }

    @Redirect(method = "setValueFromMouse", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;width:I",
            opcode = Opcodes.GETFIELD))
    private int aetherium$trackWidth(AbstractSliderButton slider) {
        return PauseSkin.trackWidth(slider);
    }
}
