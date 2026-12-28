package com.aetherium.auth.client;

/** Tiempo de la carga en curso y turno de los consejos. */
final class Loading {
    /** Ritmo de los GIF originales (ya a 0.5x): 3,34 s por consejo. */
    private static final long TIP_MILLIS = 3340L;
    /** 9 consejos de cada GIF. */
    private static final int TIPS = 18;

    private static long start;
    private static long duration;
    /** La siguiente carga continúa donde quedó la anterior. */
    private static int firstTip;

    private Loading() {}

    static void begin(int seconds) {
        duration = Math.max(1, Math.min(seconds, 120)) * 1000L;
        start = 0L;
    }

    /** El tiempo corre desde que la pantalla se dibuja: al cambiar de mundo el juego puede congelarse antes. */
    static void shown() {
        if (start == 0L) start = System.nanoTime();
    }

    static boolean active() {
        return duration > 0;
    }

    static boolean finished() {
        return elapsed() >= duration;
    }

    static void end() {
        if (active()) {
            long shown = (Math.min(elapsed(), duration) + TIP_MILLIS - 1) / TIP_MILLIS;
            firstTip = (int) ((firstTip + shown) % TIPS);
        }
        duration = 0;
    }

    static float progress() {
        return duration == 0 ? 1.0F : Math.min(1.0F, elapsed() / (float) duration);
    }

    static int tip() {
        return (int) ((firstTip + elapsed() / TIP_MILLIS) % TIPS);
    }

    private static long elapsed() {
        return start == 0L ? 0L : (System.nanoTime() - start) / 1_000_000L;
    }
}
