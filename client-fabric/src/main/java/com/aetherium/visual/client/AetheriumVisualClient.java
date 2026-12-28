package com.aetherium.visual.client;

import com.aetherium.visual.client.network.ActionPayload;
import com.aetherium.visual.client.network.AssetChunkPayload;
import com.aetherium.visual.client.network.AssetRequestPayload;
import com.aetherium.visual.client.network.ControlManifestPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class AetheriumVisualClient implements ClientModInitializer {
    public static final String MOD_ID = "aetherium_visuals";
    private static KeyMapping openMenuKey;

    @Override
    public void onInitializeClient() {
        VisualSettings.load();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("aetherium", "visual_hud"), (context, deltaTracker) -> FrameHud.render(context));
        PayloadTypeRegistry.clientboundPlay().register(ControlManifestPayload.ID, ControlManifestPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AssetChunkPayload.ID, AssetChunkPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AssetRequestPayload.ID, AssetRequestPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.ID, ActionPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(ControlManifestPayload.ID, (payload, context) -> {
            DynamicUiConfig.apply(payload.json());
            if (context.client().currentScreen instanceof MainMenuScreen menu) menu.refresh();
        });
        ClientPlayNetworking.registerGlobalReceiver(AssetChunkPayload.ID,
                (payload, context) -> RemoteAssets.receive(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            DynamicUiConfig.reset();
            RemoteAssets.clear();
        }));

        openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.aetherium_visuals.open_menu",
                InputConstants.Type.KEYSYM,
                69,
                "category.aetherium_visuals"
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.consumeClick()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreenAndShow(new MainMenuScreen());
                }
            }
        });
    }
}
