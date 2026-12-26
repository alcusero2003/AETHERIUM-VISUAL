package com.aetherium.visual.client;

import com.aetherium.visual.client.network.ActionPayload;
import com.aetherium.visual.client.network.AssetChunkPayload;
import com.aetherium.visual.client.network.AssetRequestPayload;
import com.aetherium.visual.client.network.ControlManifestPayload;
import com.aetherium.visual.client.network.OpenMenuPayload;
import com.aetherium.visual.client.network.PlayerProfilePayload;
import com.aetherium.visual.client.network.PlayerProfileRequestPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class AetheriumVisualClient implements ClientModInitializer {
    public static final String MOD_ID = "aetherium_visuals";
    private static KeyBinding openMenuKey;

    private static void requestProfile() {
        if (ClientPlayNetworking.canSend(PlayerProfileRequestPayload.ID)) {
            ClientPlayNetworking.send(new PlayerProfileRequestPayload());
        }
    }

    @Override
    public void onInitializeClient() {
        VisualSettings.load();
        GameClient.init();
        AuctionClient.register();
        HudRenderCallback.EVENT.register((context, tickCounter) -> FrameHud.render(context));
        PayloadTypeRegistry.playS2C().register(ControlManifestPayload.ID, ControlManifestPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AssetChunkPayload.ID, AssetChunkPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AssetRequestPayload.ID, AssetRequestPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.ID, ActionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PlayerProfileRequestPayload.ID, PlayerProfileRequestPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(ControlManifestPayload.ID, (payload, context) -> {
            DynamicUiConfig.apply(payload.json());
            if (context.client().currentScreen instanceof MainMenuScreen menu) menu.refresh();
        });
        ClientPlayNetworking.registerGlobalReceiver(AssetChunkPayload.ID,
                (payload, context) -> RemoteAssets.receive(payload));
        // Otro mod de AETHERIUM podría haber registrado ya estos canales: en ese caso se le ceden.
        try {
            PayloadTypeRegistry.playS2C().register(PlayerProfilePayload.ID, PlayerProfilePayload.CODEC);
            ClientPlayNetworking.registerGlobalReceiver(PlayerProfilePayload.ID,
                    (payload, context) -> DynamicUiConfig.profile(payload));
        } catch (IllegalArgumentException exception) {
            System.err.println("[AETHERIUM Visual] Canal de perfil ocupado: " + exception.getMessage());
        }
        try {
            PayloadTypeRegistry.playS2C().register(OpenMenuPayload.ID, OpenMenuPayload.CODEC);
            ClientPlayNetworking.registerGlobalReceiver(OpenMenuPayload.ID,
                    (payload, context) -> context.client().setScreen(new MainMenuScreen()));
        } catch (IllegalArgumentException exception) {
            System.err.println("[AETHERIUM Visual] Canal de menú ocupado: " + exception.getMessage());
        }
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            DynamicUiConfig.reset();
            RemoteAssets.clear();
            AuctionClient.clear();
        }));

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aetherium_visuals.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_E,
                "category.aetherium_visuals"
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    requestProfile();
                    GameClient.requestCharacter();
                    client.setScreen(new MainMenuScreen());
                }
            }
        });
    }
}
