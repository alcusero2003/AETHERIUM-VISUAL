package com.aetherium.visual.client;

import com.aetherium.visual.client.network.GamePayloads;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/** Conexión de personaje, habilidades, avisos y tienda. */
final class GameClient {
    /** Ticks que faltan para pedir los datos del personaje tras entrar; -1 = nada pendiente. */
    private static int requestIn = -1;
    /** Clase cuyo árbol de habilidades ya se pidió. */
    private static String skillsFor = "";

    private GameClient() {}

    static void init() {
        receive(GamePayloads.Character.ID, GamePayloads.Character.CODEC, payload -> {
            GameData.character(payload.json());
            if (GameData.character != null) requestSkills(GameData.character.classId());
        });
        receive(GamePayloads.Races.ID, GamePayloads.Races.CODEC,
                payload -> GameData.races = GameData.options(payload.json(), GameData.races));
        receive(GamePayloads.Classes.ID, GamePayloads.Classes.CODEC,
                payload -> GameData.classes = GameData.options(payload.json(), GameData.classes));
        receive(GamePayloads.Skills.ID, GamePayloads.Skills.CODEC, payload -> GameData.skills(payload.json()));
        receive(GamePayloads.Shop.ID, GamePayloads.Shop.CODEC, payload -> GameData.shop(payload.json()));
        receive(GamePayloads.Notice.ID, GamePayloads.Notice.CODEC, payload -> NoticeHud.add(payload.json()));

        send(GamePayloads.CharacterRequest.ID, GamePayloads.CharacterRequest.CODEC);
        send(GamePayloads.CharacterSelect.ID, GamePayloads.CharacterSelect.CODEC);
        send(GamePayloads.SkillUse.ID, GamePayloads.SkillUse.CODEC);
        send(GamePayloads.ShopRequest.ID, GamePayloads.ShopRequest.CODEC);
        send(GamePayloads.ShopBuy.ID, GamePayloads.ShopBuy.CODEC);

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            SkillHud.render(context);
            NoticeHud.render(context);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> GameData.chat(message.getString()));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> requestIn = 100);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            GameData.reset();
            NoticeHud.clear();
            requestIn = -1;
            skillsFor = "";
        }));

        KeyBinding[] slots = new KeyBinding[9];
        for (int i = 0; i < 9; i++) {
            slots[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.aetherium_visuals.skill_" + (i + 1), InputUtil.Type.KEYSYM,
                    GLFW.GLFW_KEY_KP_1 + i, "category.aetherium_visuals"));
        }
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (requestIn > 0) requestIn--;
            else if (requestIn == 0) {
                requestIn = -1;
                requestCharacter();
            }
            for (int i = 0; i < 9; i++) {
                while (slots[i].wasPressed()) {
                    if (GameData.skills != null && client.currentScreen == null
                            && ClientPlayNetworking.canSend(GamePayloads.SkillUse.ID)) {
                        ClientPlayNetworking.send(new GamePayloads.SkillUse(i + 1));
                    }
                }
            }
        });
    }

    static void requestCharacter() {
        if (ClientPlayNetworking.canSend(GamePayloads.CharacterRequest.ID)) {
            ClientPlayNetworking.send(new GamePayloads.CharacterRequest());
        }
    }

    /** Al abrir la pantalla se pide de nuevo: el nivel puede haber subido. */
    static void refreshSkills() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (GameData.character != null && !GameData.character.classId().isBlank() && client.player != null) {
            client.player.networkHandler.sendChatCommand("habilidad menu");
        }
    }

    /** El plugin solo envía el árbol como respuesta a /habilidad menu. */
    private static void requestSkills(String classId) {
        if (classId.equals(skillsFor)) return;
        skillsFor = classId;
        GameData.skills = null;
        GameData.cooldowns.clear();
        MinecraftClient client = MinecraftClient.getInstance();
        if (!classId.isBlank() && client.player != null) {
            client.player.networkHandler.sendChatCommand("habilidad menu");
        }
    }

    private static <T extends CustomPayload> void receive(CustomPayload.Id<T> id,
            PacketCodec<RegistryByteBuf, T> codec, Consumer<T> handler) {
        // Si otro mod ya registró el canal, se le cede.
        try {
            PayloadTypeRegistry.playS2C().register(id, codec);
            ClientPlayNetworking.registerGlobalReceiver(id, (payload, context) -> {
                handler.accept(payload);
                if (context.client().currentScreen instanceof DataScreen screen) screen.refresh();
            });
        } catch (IllegalArgumentException exception) {
            System.err.println("[AETHERIUM Visual] Canal ocupado: " + exception.getMessage());
        }
    }

    private static <T extends CustomPayload> void send(CustomPayload.Id<T> id,
            PacketCodec<RegistryByteBuf, T> codec) {
        try {
            PayloadTypeRegistry.playC2S().register(id, codec);
        } catch (IllegalArgumentException exception) {
            System.err.println("[AETHERIUM Visual] Canal ocupado: " + exception.getMessage());
        }
    }
}
