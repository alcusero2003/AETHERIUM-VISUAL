package com.aetherium.visual.client;

/** Escalera de rangos; los IDs coinciden con AdventurerRank de AETHERIUM-CHARACTERS. */
final class Ranks {
    private static final String[] IDS = {
            "F", "E", "D", "C", "B", "A", "S", "SS", "SSS", "SSS_PLUS", "LEGENDARIO", "MITICO"
    };
    private static final String[] NAMES = {
            "F", "E", "D", "C", "B", "A", "S", "SS", "SSS", "SSS+", "Leyenda", "Mítico"
    };
    static final int COUNT = IDS.length;

    private Ranks() {}

    static String id(int index) { return IDS[index]; }

    static String name(int index) { return NAMES[index]; }

    /** -1 si el servidor no informó un rango conocido. */
    static int indexOf(String id) {
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(id)) return i;
        }
        return -1;
    }
}
