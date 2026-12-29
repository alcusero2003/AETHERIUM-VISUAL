package com.aetherium.visual.client.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Canales de personaje, habilidades (CHARACTERS), avisos y tienda (CONTROL). */
public final class GamePayloads {
    private static final int MAX_JSON = 262_144;

    private GamePayloads() {}

    private static <T extends CustomPacketPayload> StreamCodec<RegistryFriendlyByteBuf, T> json(
            java.util.function.Function<String, T> factory) {
        return StreamCodec.ofMember((payload, buffer) -> {
            throw new UnsupportedOperationException("El cliente solo recibe este canal");
        }, buffer -> factory.apply(buffer.readUtf(MAX_JSON)));
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("aetherium", path));
    }

    public record Character(String json) implements CustomPacketPayload {
        public static final Type<Character> ID = GamePayloads.id("character_profile");
        public static final StreamCodec<RegistryFriendlyByteBuf, Character> CODEC = GamePayloads.json(Character::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Races(String json) implements CustomPacketPayload {
        public static final Type<Races> ID = GamePayloads.id("character_races");
        public static final StreamCodec<RegistryFriendlyByteBuf, Races> CODEC = GamePayloads.json(Races::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Classes(String json) implements CustomPacketPayload {
        public static final Type<Classes> ID = GamePayloads.id("character_classes");
        public static final StreamCodec<RegistryFriendlyByteBuf, Classes> CODEC = GamePayloads.json(Classes::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Skills(String json) implements CustomPacketPayload {
        public static final Type<Skills> ID = GamePayloads.id("characters_menu");
        public static final StreamCodec<RegistryFriendlyByteBuf, Skills> CODEC = GamePayloads.json(Skills::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Notice(String json) implements CustomPacketPayload {
        public static final Type<Notice> ID = GamePayloads.id("notice");
        public static final StreamCodec<RegistryFriendlyByteBuf, Notice> CODEC = GamePayloads.json(Notice::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Shop(String json) implements CustomPacketPayload {
        public static final Type<Shop> ID = GamePayloads.id("shop");
        public static final StreamCodec<RegistryFriendlyByteBuf, Shop> CODEC = GamePayloads.json(Shop::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record CharacterRequest() implements CustomPacketPayload {
        public static final Type<CharacterRequest> ID = GamePayloads.id("character_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, CharacterRequest> CODEC =
                StreamCodec.ofMember((payload, buffer) -> buffer.writeByte(1), buffer -> new CharacterRequest());
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record CharacterSelect(String choice) implements CustomPacketPayload {
        public static final Type<CharacterSelect> ID = GamePayloads.id("character_select");
        public static final StreamCodec<RegistryFriendlyByteBuf, CharacterSelect> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> buffer.writeUtf(payload.choice(), 128),
                buffer -> new CharacterSelect(buffer.readUtf(128)));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record SkillUse(int slot) implements CustomPacketPayload {
        public static final Type<SkillUse> ID = GamePayloads.id("characters_skill");
        public static final StreamCodec<RegistryFriendlyByteBuf, SkillUse> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> buffer.writeByte(payload.slot()),
                buffer -> new SkillUse(buffer.readByte()));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record ShopRequest(String shop) implements CustomPacketPayload {
        public static final Type<ShopRequest> ID = GamePayloads.id("shop_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, ShopRequest> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> buffer.writeUtf(payload.shop(), 200),
                buffer -> new ShopRequest(buffer.readUtf(200)));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record ShopBuy(String order) implements CustomPacketPayload {
        public static final Type<ShopBuy> ID = GamePayloads.id("shop_buy");
        public static final StreamCodec<RegistryFriendlyByteBuf, ShopBuy> CODEC = StreamCodec.ofMember(
                (payload, buffer) -> buffer.writeUtf(payload.order(), 200),
                buffer -> new ShopBuy(buffer.readUtf(200)));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }
}
