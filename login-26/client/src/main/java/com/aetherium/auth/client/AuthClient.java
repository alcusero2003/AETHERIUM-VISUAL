package com.aetherium.auth.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.gui.screens.LevelLoadingScreen;

public final class AuthClient implements ClientModInitializer {
    /** true mientras el servidor exige registrarse o iniciar sesión. */
    private static boolean pending;
    static String message = "";

    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.clientboundPlay().register(AuthPayloads.State.TYPE, AuthPayloads.State.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AuthPayloads.Action.TYPE, AuthPayloads.Action.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(AuthPayloads.State.TYPE, (state, context) -> {
            message = state.message();
            pending = !state.authenticated();
            if (state.authenticated() && context.client().gui.screen() instanceof AuthScreen) {
                context.client().gui.setScreen(null);
            }
        });
        PayloadTypeRegistry.clientboundPlay().register(AuthPayloads.Load.TYPE, AuthPayloads.Load.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(AuthPayloads.Load.TYPE, (load, context) -> {
            message = "";
            System.out.println("Carga recibida: " + load.seconds() + " s");
            Loading.begin(load.seconds());
            context.client().gui.setScreen(new LoadingScreen());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            pending = false;
            message = "";
            Loading.end();
        });
        // Si la pantalla se cierra (por ejemplo, desde el menú de pausa) vuelve a abrirse.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Loading.active() && client.player != null) {
                var screen = client.gui.screen();
                if (Loading.finished()) {
                    Loading.end();
                    if (screen instanceof LoadingScreen) client.gui.setScreen(null);
                } else if (screen == null || screen instanceof LevelLoadingScreen) {
                    // Al cambiar de mundo el juego abre la suya: la nuestra vuelve encima.
                    client.gui.setScreen(new LoadingScreen());
                }
                return;
            }
            if (pending && client.player != null && client.gui.screen() == null) {
                client.gui.setScreen(new WelcomeScreen());
            }
        });
    }
}
