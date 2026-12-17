package net.coreloom.render;

import net.coreloom.util.Stats;
import net.minecraft.client.MinecraftClient;

import java.util.Arrays;

public final class RenderStats {
    private static final int WINDOW = 192;
    private static final float[] HISTORY = new float[WINDOW];
    private static final float[] SORTED = new float[WINDOW];

    private static int head;
    private static int filled;
    private static int sinceSort;
    private static long lastFrame;
    private static float smoothed;

    private RenderStats() {
    }

    // Вызывается из начала кадра: 1% low берём по окну последних ~3 секунд,
    // рядом держим сглаженное время кадра, чтобы цифра не дёргалась.
    public static void frame() {
        long now = System.nanoTime();
        long prev = lastFrame;
        lastFrame = now;
        if (prev == 0L) {
            return;
        }
        float ms = (now - prev) / 1_000_000.0f;
        if (ms <= 0.0f || ms > 2000.0f) {
            return;
        }
        smoothed += (ms - smoothed) * 0.2f;
        Stats.frameMs = smoothed;
        HISTORY[head] = ms;
        head = (head + 1) % WINDOW;
        if (filled < WINDOW) {
            filled++;
        }
        if (++sinceSort >= 20) {
            sinceSort = 0;
            Stats.lowFps = lowFps();
        }
    }

    private static int lowFps() {
        if (filled == 0) {
            return 0;
        }
        System.arraycopy(HISTORY, 0, SORTED, 0, filled);
        Arrays.sort(SORTED, 0, filled);
        int idx = Math.min(filled - 1, (int) (filled * 0.99f));
        float worst = SORTED[idx];
        return worst <= 0.0f ? 0 : Math.round(1000.0f / worst);
    }

    public static void tick(MinecraftClient mc) {
        Runtime rt = Runtime.getRuntime();
        long used = rt.totalMemory() - rt.freeMemory();
        Stats.ramUsedMb = (int) (used >> 20);
        Stats.ramTotalMb = (int) (rt.maxMemory() >> 20);
        Stats.fps = mc.getCurrentFps();
    }

    public static void reset() {
        lastFrame = 0L;
        smoothed = 0.0f;
        head = 0;
        filled = 0;
        sinceSort = 0;
        Stats.frameMs = 0.0f;
        Stats.lowFps = 0;
    }
}
