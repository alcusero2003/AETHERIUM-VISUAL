package com.aetherium.auth;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** Formato de FriendlyByteBuf: cadenas con longitud VarInt. */
final class Wire {
    record Action(int action, String name, String password) {}

    private Wire() {}

    static byte[] state(boolean authenticated, String message) {
        byte[] text = message.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(authenticated ? 1 : 0);
        int length = text.length;
        while ((length & ~0x7F) != 0) {
            out.write((length & 0x7F) | 0x80);
            length >>>= 7;
        }
        out.write(length);
        out.writeBytes(text);
        return out.toByteArray();
    }

    /** null si el mensaje está mal formado. */
    static Action action(byte[] message) {
        ByteBuffer in = ByteBuffer.wrap(message);
        if (!in.hasRemaining()) return null;
        int action = in.get();
        String name = text(in, 128);
        String password = text(in, 256);
        return name == null || password == null || in.hasRemaining() ? null : new Action(action, name, password);
    }

    private static String text(ByteBuffer in, int maxBytes) {
        int length = 0, shift = 0, part;
        do {
            if (!in.hasRemaining() || shift > 14) return null;
            part = in.get();
            length |= (part & 0x7F) << shift;
            shift += 7;
        } while ((part & 0x80) != 0);
        if (length > maxBytes || length > in.remaining()) return null;
        byte[] data = new byte[length];
        in.get(data);
        return new String(data, StandardCharsets.UTF_8);
    }
}
