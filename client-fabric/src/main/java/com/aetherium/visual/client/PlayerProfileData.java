package com.aetherium.visual.client;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Locale;

/** Read-only snapshot received from the authoritative Paper-side CHARACTERS plugin. */
public final class PlayerProfileData {
    private static volatile Snapshot current = Snapshot.empty();

    private PlayerProfileData() { }

    public static Snapshot current() {
        return current;
    }

    public static void receive(byte[] payload) {
        if (payload == null || payload.length == 0 || payload.length > 8192) return;
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload))) {
            int version = input.readUnsignedByte();
            if (version != 1) return;

            String pactType = input.readUTF();
            String pactName = input.readUTF();
            String rank = input.readUTF();
            String faction = input.readUTF();
            String guild = input.readUTF();
            double money = input.readDouble();

            int titleCount = input.readUnsignedByte();
            if (titleCount > 12) return;
            String title = "";
            for (int i = 0; i < titleCount; i++) {
                String type = input.readUTF();
                String name = input.readUTF();
                if (title.isBlank()) title = name.isBlank() ? type : name;
            }

            if (!Double.isFinite(money)) money = 0.0;
            current = new Snapshot(pactType, pactName, rank, faction, guild, money, title, true);
        } catch (IOException | RuntimeException ignored) {
            // A malformed or incompatible packet must never crash the client.
        }
    }

    public static void reset() {
        current = Snapshot.empty();
    }

    public record Snapshot(String pactType, String pactName, String rank, String faction,
                           String guild, double money, String title, boolean received) {
        static Snapshot empty() {
            return new Snapshot("", "", "", "", "", 0.0, "", false);
        }

        public String rankOr(String fallback) {
            return valueOr(rank, fallback);
        }

        public String clanOrFaction() {
            return valueOr(guild, faction);
        }

        public String moneyLabel() {
            return received ? String.format(Locale.ROOT, "%.2f AC", money) : "—";
        }

        public String titleLabel() {
            return valueOr(title, "—");
        }

        public String pactLabel() {
            String value = (pactType + " " + pactName).trim();
            return value.isBlank() ? "—" : value;
        }

        private static String valueOr(String value, String fallback) {
            return value == null || value.isBlank() ? fallback : value;
        }
    }
}
