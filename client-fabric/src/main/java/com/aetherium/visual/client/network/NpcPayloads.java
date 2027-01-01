package com.aetherium.visual.client.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Protocolo v3 de diálogos de AETHERIUM NPC LIFE. */
public final class NpcPayloads {
    private static final int PROTOCOL = 3;

    private NpcPayloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("aetherium", path));
    }

    public static final int OPEN = 0;
    public static final int REPLY = 1;
    public static final int CLOSE = 2;
    public static final int NOTICE = 3;

    /** tab: 0 Trato, 1 Seguir, 2 Ruta, 3 Militar. */
    public record Button(String id, String label, int tab) {}

    /** mode: OPEN conversación nueva, REPLY lo que dice el NPC, CLOSE cerrar la ventana, NOTICE aviso del juego. */
    public record Dialogue(int mode, int entityId, String image, String name, String title, String line,
                           int friendship, String friendshipName, boolean ai, boolean thinking, List<Button> buttons) implements CustomPacketPayload {
        public static final Type<Dialogue> ID = NpcPayloads.id("npc_dialogue_v3");
        public static final StreamCodec<RegistryFriendlyByteBuf, Dialogue> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> { throw new UnsupportedOperationException("Solo se recibe"); },
                buffer -> {
                    int version = buffer.readUnsignedByte();
                    if (version != PROTOCOL) throw new IllegalArgumentException("Protocolo de NPC incompatible: " + version);
                    int mode = buffer.readUnsignedByte();
                    int entityId = buffer.readInt();
                    String image = EconomyPayloads.readUtf(buffer);
                    String name = EconomyPayloads.readUtf(buffer);
                    String title = EconomyPayloads.readUtf(buffer);
                    String line = EconomyPayloads.readUtf(buffer);
                    int friendship = buffer.readUnsignedByte();
                    String friendshipName = EconomyPayloads.readUtf(buffer);
                    int flags = buffer.readUnsignedByte();
                    int count = buffer.readUnsignedByte();
                    List<Button> buttons = new ArrayList<>(count);
                    for (int i = 0; i < count; i++)
                        buttons.add(new Button(EconomyPayloads.readUtf(buffer), EconomyPayloads.readUtf(buffer),
                                buffer.readUnsignedByte()));
                    return new Dialogue(mode, entityId, image, name, title, line, friendship, friendshipName,
                            (flags & 1) != 0, (flags & 2) != 0, List.copyOf(buttons));
                });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    /** Lo que el jugador escribe al NPC. */
    public record Chat(String text) implements CustomPacketPayload {
        public static final Type<Chat> ID = NpcPayloads.id("npc_chat");
        public static final StreamCodec<RegistryFriendlyByteBuf, Chat> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> {
                    buffer.writeByte(PROTOCOL);
                    EconomyPayloads.writeUtf(buffer, payload.text());
                },
                buffer -> { throw new UnsupportedOperationException("Solo se envía"); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Action(String action) implements CustomPacketPayload {
        public static final Type<Action> ID = NpcPayloads.id("npc_action");
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> {
                    buffer.writeByte(PROTOCOL);
                    EconomyPayloads.writeUtf(buffer, payload.action());
                },
                buffer -> { throw new UnsupportedOperationException("Solo se envía"); });
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }
}
