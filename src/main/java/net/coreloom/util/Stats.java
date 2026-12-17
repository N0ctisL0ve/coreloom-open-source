package net.coreloom.util;

import java.util.concurrent.atomic.AtomicLong;

public final class Stats {
    public static final AtomicLong CULLED_ENTITIES = new AtomicLong();
    public static final AtomicLong CULLED_BLOCK_ENTITIES = new AtomicLong();
    public static final AtomicLong CULLED_PARTICLES = new AtomicLong();
    public static final AtomicLong THROTTLED_TICKS = new AtomicLong();

    public static volatile int fps;
    public static volatile int lowFps;
    public static volatile float frameMs;
    public static volatile int ramUsedMb;
    public static volatile int ramTotalMb;

    public static volatile int frameEntities;
    public static volatile int frameBlockEntities;
    public static volatile int frameParticles;

    private Stats() {
    }

    public static int frameCulled() {
        return frameEntities + frameBlockEntities + frameParticles;
    }

    public static void resetFrameCounters() {
        frameEntities = 0;
        frameBlockEntities = 0;
        frameParticles = 0;
    }

    public static void resetCounters() {
        CULLED_ENTITIES.set(0);
        CULLED_BLOCK_ENTITIES.set(0);
        CULLED_PARTICLES.set(0);
        THROTTLED_TICKS.set(0);
        resetFrameCounters();
    }
}
