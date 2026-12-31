package com.aetherium.visual.client;

import com.aetherium.visual.client.network.ActionPayload;
import com.aetherium.visual.client.network.AssetChunkPayload;
import com.aetherium.visual.client.network.AssetRequestPayload;
import com.aetherium.visual.client.network.ControlManifestPayload;
import com.aetherium.visual.client.network.OpenMenuPayload;
import com.aetherium.visual.client.network.OpenScreenPayload;
import com.aetherium.visual.client.network.PlayerProfilePayload;
import com.aetherium.visual.client.network.PlayerProfileRequestPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;

public final class AetheriumVisualClient implements ClientModInitializer {
    static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            net.minecraft.resources.Identifier.fromNamespaceAndPath("aetherium_visuals", "main"));
    public static final String MOD_ID = "aetherium_visuals";
    private static KeyMapping openMenuKey;
    private static KeyMapping inventoryKey;

    private static void requestProfile() {
        if (ClientPlayNetworking.canSend(PlayerProfileRequestPayload.ID)) {
            ClientPlayNetworking.send(new PlayerProfileRequestPayload());
        }
    }

    @Override
    public void onInitializeClient() {
        VisualSettings.load();
        Sounds.init();
        CursorLayer.init();
        GameClient.init();
        AuctionClient.register();
        ExtraSlots.register();
        HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("aetherium", "hud_aetheriumvisualclient"), context -> FrameHud.render(context));
        PayloadTypeRegistry.clientboundPlay().register(ControlManifestPayload.ID, ControlManifestPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AssetChunkPayload.ID, AssetChunkPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AssetRequestPayload.ID, AssetRequestPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ActionPayload.ID, ActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(PlayerProfileRequestPayload.ID, PlayerProfileRequestPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(ControlManifestPayload.ID, (payload, context) -> {
            DynamicUiConfig.apply(payload.json());
            if (context.client().gui.screen() instanceof MainMenuScreen menu) menu.refresh();
        });
        ClientPlayNetworking.registerGlobalReceiver(AssetChunkPayload.ID,
                (payload, context) -> RemoteAssets.receive(payload));
        // Otro mod de AETHERIUM podría haber registrado ya estos canales: en ese caso se le ceden.
        try {
            PayloadTypeRegistry.clientboundPlay().register(PlayerProfilePayload.ID, PlayerProfilePayload.CODEC);
            ClientPlayNetworking.registerGlobalReceiver(PlayerProfilePayload.ID,
                    (payload, context) -> DynamicUiConfig.profile(payload));
        } catch (IllegalArgumentException exception) {
            System.err.println("[AETHERIUM Visual] Canal de perfil ocupado: " + exception.getMessage());
        }
        try {
            PayloadTypeRegistry.clientboundPlay().register(OpenMenuPayload.ID, OpenMenuPayload.CODEC);
            ClientPlayNetworking.registerGlobalReceiver(OpenMenuPayload.ID,
                    (payload, context) -> context.client().gui.setScreen(new MainMenuScreen()));
        } catch (IllegalArgumentException exception) {
            System.err.println("[AETHERIUM Visual] Canal de menú ocupado: " + exception.getMessage());
        }
        PayloadTypeRegistry.clientboundPlay().register(OpenScreenPayload.ID, OpenScreenPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(OpenScreenPayload.ID, (payload, context) -> {
            if (ServerScreens.get(payload.screen()) != null) {
                context.client().gui.setScreen(new ServerScreen(null, payload.screen()));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            DynamicUiConfig.reset();
            RemoteAssets.clear();
            AuctionClient.clear();
            ExtraSlots.clear();
        }));

        openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.aetherium_visuals.open_menu",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_E,
                AetheriumVisualClient.CATEGORY
        ));
        inventoryKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.aetherium_visuals.inventory",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_I,
                AetheriumVisualClient.CATEGORY
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (inventoryKey.consumeClick()) {
                if (client.gui.screen() == null) RpgInventoryScreen.open(client);
            }
        });
        // Procesar antes de handleKeybinds de Minecraft: así la pantalla personalizada
        // se abre primero y la tecla E no alcanza a abrir el inventario vanilla.
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            while (openMenuKey.consumeClick()) {
                if (client.player != null && client.gui.screen() == null) {
                    requestProfile();
                    GameClient.requestCharacter();
                    client.gui.setScreen(new MainMenuScreen());
                }
            }
        });
    }
}
