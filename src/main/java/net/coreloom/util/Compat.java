package net.coreloom.util;

import net.coreloom.Coreloom;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Detects mods that already do the same work as Coreloom. Every flag is resolved
 * once during class initialisation, so hot paths only read a static boolean.
 */
public final class Compat {
    public static final boolean SODIUM = any("sodium", "embeddium", "rubidium");
    public static final boolean LITHIUM = any("lithium");
    public static final boolean ENTITY_CULLING = any("entityculling");
    public static final boolean FERRITE_CORE = any("ferritecore");
    public static final boolean MODERN_FIX = any("modernfix");
    public static final boolean MORE_CULLING = any("moreculling");

    private Compat() {
    }

    private static boolean any(String... ids) {
        FabricLoader loader = FabricLoader.getInstance();
        for (String id : ids) {
            if (loader.isModLoaded(id)) {
                return true;
            }
        }
        return false;
    }

    public static void log() {
        if (SODIUM) {
            Coreloom.LOG.info("Sodium detected: chunk rendering stays untouched");
        }
        if (LITHIUM) {
            Coreloom.LOG.info("Lithium detected: built-in AI throttling disabled");
        }
        if (ENTITY_CULLING) {
            Coreloom.LOG.info("EntityCulling detected: frustum/occlusion left to it, distance caps stay active");
        }
        if (FERRITE_CORE || MODERN_FIX) {
            Coreloom.LOG.info("FerriteCore/ModernFix detected: string interning disabled");
        }
        if (MORE_CULLING) {
            Coreloom.LOG.info("MoreCulling detected: leaves and block face culling stay with it");
        }
    }
}
