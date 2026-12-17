package net.coreloom.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;

public final class PlayerSnapshot {
    private static volatile ClientWorld world;
    private static volatile RegistryKey<World> dimension;
    private static volatile double x;
    private static volatile double y;
    private static volatile double z;

    private PlayerSnapshot() {
    }

    public static void update(MinecraftClient mc) {
        ClientWorld w = mc.world;
        ClientPlayerEntity player = mc.player;
        if (w == null || player == null) {
            clear();
            return;
        }
        x = player.getX();
        y = player.getY();
        z = player.getZ();
        dimension = w.getRegistryKey();
        world = w;
    }

    public static ClientWorld world() {
        return world;
    }

    public static RegistryKey<World> dimension() {
        return dimension;
    }

    public static double distSq(double px, double py, double pz) {
        double dx = px - x;
        double dy = py - y;
        double dz = pz - z;
        return dx * dx + dy * dy + dz * dz;
    }

    public static double x() {
        return x;
    }

    public static double y() {
        return y;
    }

    public static double z() {
        return z;
    }

    public static void clear() {
        world = null;
        dimension = null;
    }
}
