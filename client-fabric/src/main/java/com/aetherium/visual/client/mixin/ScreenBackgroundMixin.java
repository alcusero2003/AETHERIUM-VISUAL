package com.aetherium.visual.client.mixin;

import com.aetherium.visual.client.PauseSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cambia el fondo oscurecido de los menús de Esc por el fondo de la interfaz. */
@Mixin({Screen.class, PauseScreen.class})
public abstract class ScreenBackgroundMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void aetherium$background(GuiGraphicsExtractor context, CallbackInfo info) {
        if (PauseSkin.background(context, (Screen) (Object) this)) info.cancel();
    }
}
