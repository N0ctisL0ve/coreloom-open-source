package net.coreloom.memory;

import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import net.coreloom.Coreloom;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

/**
 * Render-thread only cache for the occlusion raycaster. Values pack the tick
 * stamp and the "fully blocks sight" flag into one long, so a lookup is a
 * single hash access with no boxing, no synchronization and no shape objects.
 */
public final class OcclusionCache {
    private static final int MAX = 32768;
    private static final Long2LongLinkedOpenHashMap CACHE = new Long2LongLinkedOpenHashMap(4096);
    private static long tick = 1L;
    private static int ttl = 200;

    private OcclusionCache() {
    }

    public static void tick() {
        tick++;
        ttl = Coreloom.cfg().cacheTtl;
    }

    public static boolean isOpaque(BlockView view, BlockPos pos) {
        if (!Coreloom.cfg().blockCache) {
            return view.getBlockState(pos).isOpaqueFullCube(view, pos);
        }
        long key = pos.asLong();
        long now = tick;
        long packed = CACHE.get(key);
        if (packed != 0L && now - (packed >>> 1) <= ttl) {
            return (packed & 1L) != 0L;
        }
        boolean opaque = view.getBlockState(pos).isOpaqueFullCube(view, pos);
        CACHE.put(key, (now << 1) | (opaque ? 1L : 0L));
        while (CACHE.size() > MAX) {
            CACHE.removeFirstLong();
        }
        return opaque;
    }

    public static void invalidate(long key) {
        CACHE.remove(key);
    }

    public static int size() {
        return CACHE.size();
    }

    public static void clear() {
        CACHE.clear();
    }
}
