package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Canales de personaje, habilidades (CHARACTERS), avisos y tienda (CONTROL). */
public final class GamePayloads {
    private static final int MAX_JSON = 262_144;

    private GamePayloads() {}

    private static <T extends CustomPayload> PacketCodec<RegistryByteBuf, T> json(
            java.util.function.Function<String, T> factory) {
        return PacketCodec.of((payload, buffer) -> {
            throw new UnsupportedOperationException("El cliente solo recibe este canal");
        }, buffer -> factory.apply(buffer.readString(MAX_JSON)));
    }

    private static <T extends CustomPayload> CustomPayload.Id<T> id(String path) {
        return new CustomPayload.Id<>(Identifier.of("aetherium", path));
    }

    public record Character(String json) implements CustomPayload {
        public static final Id<Character> ID = GamePayloads.id("character_profile");
        public static final PacketCodec<RegistryByteBuf, Character> CODEC = GamePayloads.json(Character::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Races(String json) implements CustomPayload {
        public static final Id<Races> ID = GamePayloads.id("character_races");
        public static final PacketCodec<RegistryByteBuf, Races> CODEC = GamePayloads.json(Races::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Classes(String json) implements CustomPayload {
        public static final Id<Classes> ID = GamePayloads.id("character_classes");
        public static final PacketCodec<RegistryByteBuf, Classes> CODEC = GamePayloads.json(Classes::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Skills(String json) implements CustomPayload {
        public static final Id<Skills> ID = GamePayloads.id("characters_menu");
        public static final PacketCodec<RegistryByteBuf, Skills> CODEC = GamePayloads.json(Skills::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Notice(String json) implements CustomPayload {
        public static final Id<Notice> ID = GamePayloads.id("notice");
        public static final PacketCodec<RegistryByteBuf, Notice> CODEC = GamePayloads.json(Notice::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Shop(String json) implements CustomPayload {
        public static final Id<Shop> ID = GamePayloads.id("shop");
        public static final PacketCodec<RegistryByteBuf, Shop> CODEC = GamePayloads.json(Shop::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CharacterRequest() implements CustomPayload {
        public static final Id<CharacterRequest> ID = GamePayloads.id("character_request");
        public static final PacketCodec<RegistryByteBuf, CharacterRequest> CODEC =
                PacketCodec.of((payload, buffer) -> buffer.writeByte(1), buffer -> new CharacterRequest());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CharacterSelect(String choice) implements CustomPayload {
        public static final Id<CharacterSelect> ID = GamePayloads.id("character_select");
        public static final PacketCodec<RegistryByteBuf, CharacterSelect> CODEC = PacketCodec.of(
                (payload, buffer) -> buffer.writeString(payload.choice(), 128),
                buffer -> new CharacterSelect(buffer.readString(128)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SkillUse(int slot) implements CustomPayload {
        public static final Id<SkillUse> ID = GamePayloads.id("characters_skill");
        public static final PacketCodec<RegistryByteBuf, SkillUse> CODEC = PacketCodec.of(
                (payload, buffer) -> buffer.writeByte(payload.slot()),
                buffer -> new SkillUse(buffer.readByte()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record ShopRequest(String shop) implements CustomPayload {
        public static final Id<ShopRequest> ID = GamePayloads.id("shop_request");
        public static final PacketCodec<RegistryByteBuf, ShopRequest> CODEC = PacketCodec.of(
                (payload, buffer) -> buffer.writeString(payload.shop(), 200),
                buffer -> new ShopRequest(buffer.readString(200)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record ShopBuy(String order) implements CustomPayload {
        public static final Id<ShopBuy> ID = GamePayloads.id("shop_buy");
        public static final PacketCodec<RegistryByteBuf, ShopBuy> CODEC = PacketCodec.of(
                (payload, buffer) -> buffer.writeString(payload.order(), 200),
                buffer -> new ShopBuy(buffer.readString(200)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }
}
