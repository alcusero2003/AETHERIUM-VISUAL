package com.aetherium.visual.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

/** Tecla de acceso rápido al inventario. La elige el jugador, pero nunca la E (abre el menú principal). */
final class InventoryKey {
    private static KeyMapping mapping;

    private InventoryKey() {}

    static void register() {
        mapping = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.aetherium_visuals.inventory", InputConstants.Type.KEYBOARD, InputConstants.KEY_I,
                AetheriumVisualClient.CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // También se puede cambiar desde Controles de Minecraft: ahí tampoco vale la E.
            if (usesE(client)) {
                apply(client, mapping.getDefaultKey());
                return;
            }
            while (mapping.consumeClick()) {
                if (client.gui.screen() == null) RpgInventoryScreen.open(client);
            }
        });
    }

    static KeyMapping mapping() {
        return mapping;
    }

    private static boolean usesE(Minecraft client) {
        return mapping.matches(InputConstants.getKey("key.keyboard.e"));
    }

    private static void apply(Minecraft client, InputConstants.Key key) {
        mapping.setKey(key);
        KeyMapping.resetMapping();
        client.options.save();
    }

    /** Devuelve por qué no se puede usar la tecla, o null si quedó guardada. */
    static String change(Minecraft client, KeyEvent event) {
        InputConstants.Key key = InputConstants.getKey(event);
        if (key.equals(InputConstants.getKey("key.keyboard.e")) || AetheriumVisualClient.openMenuKey.matches(event)) {
            return "Esa tecla abre el menú principal: elige otra.";
        }
        for (KeyMapping other : client.options.keyMappings) {
            if (other != mapping && other.matches(event)) {
                return "Esa tecla ya se usa para \"" + net.minecraft.network.chat.Component
                        .translatable(other.getName()).getString() + "\".";
            }
        }
        apply(client, key);
        return null;
    }
}
