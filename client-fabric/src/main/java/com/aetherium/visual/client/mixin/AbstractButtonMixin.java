package com.aetherium.visual.client.mixin;

import com.aetherium.visual.client.PauseSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cambia solo el fondo del botón en los menús de Esc; texto, icono y acción son los de Minecraft. */
@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {
    @Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
    private void aetherium$plate(GuiGraphicsExtractor context, CallbackInfo info) {
        if (PauseSkin.button(context, (AbstractButton) (Object) this)) info.cancel();
    }
}
