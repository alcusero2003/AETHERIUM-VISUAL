package com.aetherium.auth.client;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Mensajes con el plugin AETHERIUM-Auth. */
final class AuthPayloads {
    private AuthPayloads() {}

    static final int REGISTER = 1;
    static final int LOGIN = 2;

    /** Servidor → cliente. authenticated=false obliga a mostrar las pantallas. */
    record State(boolean authenticated, String message) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(Identifier.fromNamespaceAndPath("aetherium", "auth"));
        static final StreamCodec<FriendlyByteBuf, State> CODEC = CustomPacketPayload.codec(State::write, State::read);

        private static State read(FriendlyByteBuf buf) {
            return new State(buf.readBoolean(), buf.readUtf(256));
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeBoolean(authenticated);
            buf.writeUtf(message, 256);
        }

        @Override public Type<State> type() { return TYPE; }
    }

    /** Servidor → cliente: mostrar la pantalla de carga. */
    record Load(int seconds) implements CustomPacketPayload {
        static final Type<Load> TYPE = new Type<>(Identifier.fromNamespaceAndPath("aetherium", "loading"));
        static final StreamCodec<FriendlyByteBuf, Load> CODEC = CustomPacketPayload.codec(Load::write, Load::read);

        private static Load read(FriendlyByteBuf buf) {
            return new Load(buf.readInt());
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeInt(seconds);
        }

        @Override public Type<Load> type() { return TYPE; }
    }

    /** Cliente → servidor. La contraseña no se guarda en el cliente ni se escribe en el chat. */
    record Action(int action, String name, String password) implements CustomPacketPayload {
        static final Type<Action> TYPE = new Type<>(Identifier.fromNamespaceAndPath("aetherium", "auth_action"));
        static final StreamCodec<FriendlyByteBuf, Action> CODEC = CustomPacketPayload.codec(Action::write, Action::read);

        private static Action read(FriendlyByteBuf buf) {
            return new Action(buf.readByte(), buf.readUtf(32), buf.readUtf(64));
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeByte(action);
            buf.writeUtf(name, 32);
            buf.writeUtf(password, 64);
        }

        @Override public Type<Action> type() { return TYPE; }
    }
}
