package com.aetherium.visual.client.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Protocolo v2 de diálogos de AETHERIUM NPC LIFE. */
public final class NpcPayloads {
    private static final int PROTOCOL = 2;

    private NpcPayloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("aetherium", path));
    }

    public static final int OPEN = 0;
    public static final int REPLY = 1;
    public static final int CLOSE = 2;

    /** tab: 0 Charlar, 1 Órdenes, 2 Más. */
    public record Button(String id, String label, int tab) {}

    /** mode: OPEN conversación nueva, REPLY respuesta del NPC, CLOSE cerrar la ventana. */
    public record Dialogue(int mode, int entityId, String image, String name, String title, String line,
                           int friendship, String friendshipName, List<Button> buttons) implements CustomPacketPayload {
        public static final Type<Dialogue> ID = NpcPayloads.id("npc_dialogue_v2");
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
                    int count = buffer.readUnsignedByte();
                    List<Button> buttons = new ArrayList<>(count);
                    for (int i = 0; i < count; i++)
                        buttons.add(new Button(EconomyPayloads.readUtf(buffer), EconomyPayloads.readUtf(buffer),
                                buffer.readUnsignedByte()));
                    return new Dialogue(mode, entityId, image, name, title, line, friendship, friendshipName, List.copyOf(buttons));
                });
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
