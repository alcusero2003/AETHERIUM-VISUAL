package com.aetherium.visual.client;

import com.aetherium.visual.client.network.NpcPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Abre y actualiza la conversación que manda AETHERIUM NPC LIFE. */
final class NpcDialogueClient {
    private NpcDialogueClient() {}

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NpcPayloads.Dialogue.ID, NpcPayloads.Dialogue.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(NpcPayloads.Action.ID, NpcPayloads.Action.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(NpcPayloads.Chat.ID, NpcPayloads.Chat.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(NpcPayloads.Dialogue.ID, (payload, context) ->
                context.client().execute(() -> {
                    var current = context.client().gui.screen();
                    if (payload.mode() == NpcPayloads.OPEN) {
                        context.client().gui.setScreen(new NpcDialogueScreen(payload));
                    } else if (current instanceof NpcDialogueScreen screen) {
                        if (payload.mode() == NpcPayloads.CLOSE) context.client().gui.setScreen(null);
                        else if (screen.entityId() == payload.entityId()) screen.reply(payload);
                    }
                }));
    }

    static boolean say(String text) {
        if (!ClientPlayNetworking.canSend(NpcPayloads.Chat.ID)) return false;
        ClientPlayNetworking.send(new NpcPayloads.Chat(text));
        return true;
    }

    static void send(String action) {
        if (ClientPlayNetworking.canSend(NpcPayloads.Action.ID)) {
            ClientPlayNetworking.send(new NpcPayloads.Action(action));
        }
    }
}
