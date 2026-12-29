package com.aetherium.auth;

import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Intentos fallidos por IP y cuenta. Quien falla queda bloqueado desde su IP;
 * el dueño de la cuenta sigue pudiendo entrar desde la suya.
 */
final class Attempts {
    private static final int MAX = 5;
    private static final long BLOCK_MILLIS = 5 * 60_000L;

    private record Key(InetAddress address, UUID player) {}

    private final Map<Key, Integer> failures = new HashMap<>();
    /** Se consulta desde el hilo de conexión. */
    private final Map<Key, Long> blocked = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    Attempts(LongSupplier clock) {
        this.clock = clock;
    }

    /** true si con este fallo la IP queda bloqueada. */
    boolean fail(InetAddress address, UUID player) {
        Key key = new Key(address, player);
        if (failures.merge(key, 1, Integer::sum) < MAX) return false;
        failures.remove(key);
        blocked.put(key, clock.getAsLong() + BLOCK_MILLIS);
        return true;
    }

    void success(InetAddress address, UUID player) {
        failures.remove(new Key(address, player));
    }

    boolean blocked(InetAddress address, UUID player) {
        Long until = blocked.get(new Key(address, player));
        return until != null && clock.getAsLong() < until;
    }
}
