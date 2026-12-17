package net.coreloom.memory;

import java.util.concurrent.ConcurrentHashMap;

public final class Interner {
    private static final int MAX = 16384;
    private static final int MAX_LEN = 64;
    private static final ConcurrentHashMap<String, String> POOL = new ConcurrentHashMap<>(4096);

    private static volatile boolean enabled = true;

    private Interner() {
    }

    public static void setEnabled(boolean on) {
        enabled = on;
    }

    public static String intern(String value) {
        if (!enabled || value == null || value.length() > MAX_LEN) {
            return value;
        }
        String hit = POOL.get(value);
        if (hit != null) {
            return hit;
        }
        if (POOL.size() >= MAX) {
            return value;
        }
        String prev = POOL.putIfAbsent(value, value);
        return prev != null ? prev : value;
    }

    public static int size() {
        return POOL.size();
    }

    public static void clear() {
        POOL.clear();
    }

    public static void trim() {
        if (POOL.size() > MAX) {
            POOL.clear();
        }
    }
}
