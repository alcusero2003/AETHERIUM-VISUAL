package com.aetherium.visual.client;

import com.aetherium.visual.client.network.ExtraClickPayload;
import com.aetherium.visual.client.network.ExtraSlotsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.world.item.ItemStack;

import java.io.ByteArrayInputStream;
import java.util.Arrays;

/** Copia local de anillo (0), capa (1) y gemas (2 a 6). La verdad la tiene el servidor. */
final class ExtraSlots {
    static final int COUNT = 7;
    private static final ItemStack[] ITEMS = new ItemStack[COUNT];

    static {
        clear();
    }

    private ExtraSlots() {}

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(ExtraSlotsPayload.ID, ExtraSlotsPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ExtraClickPayload.ID, ExtraClickPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(ExtraSlotsPayload.ID, (payload, context) -> {
            for (int i = 0; i < COUNT; i++) {
                ITEMS[i] = i < payload.items().size() ? read(context.client(), payload.items().get(i)) : ItemStack.EMPTY;
            }
        });
    }

    private static ItemStack read(Minecraft client, byte[] bytes) {
        if (bytes.length == 0 || client.player == null) return ItemStack.EMPTY;
        try {
            var tag = NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtSizeTracker.of(2_000_000L));
            var ops = client.player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            return ItemStack.CODEC.parse(ops, tag).result().orElse(ItemStack.EMPTY);
        } catch (Exception exception) {
            System.err.println("[AETHERIUM Visual] Objeto de ranura ilegible: " + exception.getMessage());
            return ItemStack.EMPTY;
        }
    }

    static ItemStack get(int slot) {
        return ITEMS[slot];
    }

    static boolean available() {
        return ClientPlayNetworking.canSend(ExtraClickPayload.ID);
    }

    static void click(int slot) {
        if (available()) ClientPlayNetworking.send(new ExtraClickPayload(slot));
    }

    static void clear() {
        Arrays.fill(ITEMS, ItemStack.EMPTY);
    }
}
