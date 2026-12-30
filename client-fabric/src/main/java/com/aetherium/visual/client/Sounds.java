package com.aetherium.visual.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

/** Sonidos propios de la interfaz: solo los oye el jugador (archivos en assets/aetherium/sounds). */
final class Sounds {
    private static final float[] VOLUMES = {0.0F, 0.35F, 0.8F};
    private static final String[] NAMES = {"Apagados", "Bajos", "Normales"};
    private static Screen last;

    private Sounds() {}

    static int count() {
        return VOLUMES.length;
    }

    static String levelName() {
        return NAMES[VisualAppearance.sounds];
    }

    static void play(String name) {
        float volume = VOLUMES[VisualAppearance.sounds];
        if (volume <= 0) return;
        SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("aetherium", name));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(event), 1.0F, volume));
    }

    /** Un sonido al entrar en cada menú de AETHERIUM; redimensionar la ventana no lo repite. */
    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen == last) return;
            last = screen;
            if (screen instanceof MainMenuScreen) play("ui.open_menu");
            else if (screen instanceof CommerceScreen || screen instanceof ShopScreen
                    || screen instanceof AuctionScreen) play("ui.open_shop");
            else if (screen instanceof VisualLibraryScreen) play("ui.open_library");
            else if (screen instanceof DataScreen || screen instanceof CharacterScreen
                    || screen instanceof RankScreen || screen instanceof MenuSectionScreen
                    || screen instanceof SkillsScreen || screen instanceof ServerScreen) play("ui.page");
        });
    }
}
