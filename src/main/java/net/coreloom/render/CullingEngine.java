package net.coreloom.render;

import net.coreloom.Coreloom;
import net.coreloom.config.CoreloomConfig;
import net.coreloom.memory.OcclusionCache;
import net.coreloom.mixin.client.FrustumAccessor;
import net.coreloom.util.Compat;
import net.coreloom.util.Stats;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.FrustumIntersection;

/**
 * Cheap render-thread culling. Everything here is allocation free: the frustum
 * is read from JOML directly, distances are squared and the ray caster walks
 * voxels with integer steps.
 */
public final class CullingEngine {
    private static final BlockPos.Mutable PROBE = new BlockPos.Mutable();

    // Сундуки, таблички и рамки дороже остальных блочных сущностей, а на 48 блоках
    // их всё равно не разглядеть: за этой границей отрисовку можно не звать.
    private static final double FAR_ENTITY_DIST = 48.0 * 48.0;
    // Луч на 0.5 блока стоит дорого, поэтому окклюзию проверяем только вблизи
    // и с жёстким лимитом лучей на кадр.
    private static final double OCCLUSION_MIN_DIST = 12.0 * 12.0;
    private static final double OCCLUSION_MAX_DIST = 64.0 * 64.0;
    private static final int RAYS_PER_FRAME = 16;

    // Render thread only: written in setFrustum, read by the culling hooks.
    private static FrustumIntersection frustum;
    private static float frustumX;
    private static float frustumY;
    private static float frustumZ;
    private static double camX;
    private static double camY;
    private static double camZ;
    private static double fogSq = Double.MAX_VALUE;
    private static int rayBudget;

    private static long lastEntities;
    private static long lastBlockEntities;
    private static long lastParticles;

    private CullingEngine() {
    }

    public static void setFrustum(Frustum f, Vec3d cam) {
        if (f instanceof FrustumAccessor accessor) {
            frustum = accessor.coreloom$intersection();
            frustumX = (float) accessor.coreloom$offsetX();
            frustumY = (float) accessor.coreloom$offsetY();
            frustumZ = (float) accessor.coreloom$offsetZ();
        } else {
            frustum = null;
        }
        camX = cam.x;
        camY = cam.y;
        camZ = cam.z;
        rayBudget = RAYS_PER_FRAME;
        int view = MinecraftClient.getInstance().options.getViewDistance().getValue();
        double fog = (view + 1) * 16.0;
        fogSq = fog * fog;
    }

    public static void endFrame() {
        long entities = Stats.CULLED_ENTITIES.get();
        long blockEntities = Stats.CULLED_BLOCK_ENTITIES.get();
        long particles = Stats.CULLED_PARTICLES.get();
        Stats.frameEntities = (int) Math.min(Integer.MAX_VALUE, entities - lastEntities);
        Stats.frameBlockEntities = (int) Math.min(Integer.MAX_VALUE, blockEntities - lastBlockEntities);
        Stats.frameParticles = (int) Math.min(Integer.MAX_VALUE, particles - lastParticles);
        lastEntities = entities;
        lastBlockEntities = blockEntities;
        lastParticles = particles;
    }

    public static void reset() {
        frustum = null;
        lastEntities = Stats.CULLED_ENTITIES.get();
        lastBlockEntities = Stats.CULLED_BLOCK_ENTITIES.get();
        lastParticles = Stats.CULLED_PARTICLES.get();
        Stats.resetFrameCounters();
    }

    public static boolean entityVisible(Entity entity) {
        CoreloomConfig cfg = Coreloom.cfg();
        if (!cfg.entityCulling) {
            return true;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (entity instanceof PlayerEntity || entity == mc.getCameraEntity()) {
            return true;
        }
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();
        double dx = x - camX;
        double dy = y - camY;
        double dz = z - camZ;
        double distSq = dx * dx + dy * dy + dz * dz;
        // Дистанционный лимит не дублирует EntityCulling (тот режет по видимости),
        // поэтому остаётся включённым даже когда фрустум/окклюзию делает он.
        if (entity instanceof ItemFrameEntity && distSq > FAR_ENTITY_DIST) {
            Stats.CULLED_ENTITIES.incrementAndGet();
            return false;
        }
        // Абсолютный предел дальности отрисовки сущностей: EntityCulling режет
        // только перекрытых, а мобов за стеной тумана всё равно не разглядеть.
        int cap = cfg.entityRenderDistance;
        if (cap > 0 && distSq > (double) cap * cap && !keepFar(entity, cfg)) {
            Stats.CULLED_ENTITIES.incrementAndGet();
            return false;
        }
        if (Compat.ENTITY_CULLING || frustum == null) {
            return true;
        }
        Box box = entity.getBoundingBox();
        if (!visible(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) {
            Stats.CULLED_ENTITIES.incrementAndGet();
            return false;
        }
        if (cfg.occlusionCulling && distSq > 4096.0
                && occluded(x, y + entity.getHeight() * 0.5, z, 1.5)) {
            Stats.CULLED_ENTITIES.incrementAndGet();
            return false;
        }
        return true;
    }

    // Именованные, привязанные и боссы (если включена защита) не пропадают
    // по дистанции: их игрок ищет глазами.
    private static boolean keepFar(Entity entity, CoreloomConfig cfg) {
        if (entity.hasCustomName() || (entity instanceof MobEntity mob && mob.isLeashed())) {
            return true;
        }
        // Снаряды (стрелы, фаерболы, зелья, крюки) летят с любой дистанции:
        // их нельзя прятать, иначе выстрел с высоты выглядит как невидимая атака.
        if (entity instanceof ProjectileEntity) {
            return true;
        }
        if (cfg.protectBosses) {
            EntityType<?> type = entity.getType();
            return type == EntityType.WITHER || type == EntityType.ENDER_DRAGON
                    || type == EntityType.WARDEN;
        }
        return false;
    }

    public static boolean particleVisible(double x, double y, double z) {
        CoreloomConfig cfg = Coreloom.cfg();
        if (frustum == null || !cfg.particleCulling) {
            return true;
        }
        double dx = x - camX;
        double dy = y - camY;
        double dz = z - camZ;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq < 4.0) {
            return true;
        }
        if (distSq > fogSq || !visible(x - 0.5, y - 0.5, z - 0.5, x + 0.5, y + 0.5, z + 0.5)) {
            Stats.CULLED_PARTICLES.incrementAndGet();
            return false;
        }
        return true;
    }

    public static double particleDistSq(double x, double y, double z) {
        double dx = x - camX;
        double dy = y - camY;
        double dz = z - camZ;
        return dx * dx + dy * dy + dz * dz;
    }

    public static boolean blockEntityVisible(BlockEntity be) {
        CoreloomConfig cfg = Coreloom.cfg();
        if (!cfg.blockEntityCulling) {
            return true;
        }
        BlockPos pos = be.getPos();
        int bx = pos.getX();
        int by = pos.getY();
        int bz = pos.getZ();
        double dx = bx + 0.5 - camX;
        double dy = by + 0.5 - camY;
        double dz = bz + 0.5 - camZ;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq < 16.0) {
            return true;
        }
        if (distSq > FAR_ENTITY_DIST && (be instanceof ChestBlockEntity
                || be instanceof EnderChestBlockEntity || be instanceof SignBlockEntity)) {
            Stats.CULLED_BLOCK_ENTITIES.incrementAndGet();
            return false;
        }
        if (Compat.ENTITY_CULLING || frustum == null) {
            return true;
        }
        if (!visible(bx, by, bz, bx + 1.0, by + 1.0, bz + 1.0)) {
            Stats.CULLED_BLOCK_ENTITIES.incrementAndGet();
            return false;
        }
        if (cfg.occlusionCulling && occluded(bx + 0.5, by + 0.5, bz + 0.5, 1.0)) {
            Stats.CULLED_BLOCK_ENTITIES.incrementAndGet();
            return false;
        }
        return true;
    }

    private static boolean visible(double minX, double minY, double minZ,
                                   double maxX, double maxY, double maxZ) {
        FrustumIntersection f = frustum;
        if (f == null) {
            return true;
        }
        return f.testAab((float) (minX - frustumX), (float) (minY - frustumY), (float) (minZ - frustumZ),
                (float) (maxX - frustumX), (float) (maxY - frustumY), (float) (maxZ - frustumZ));
    }

    // Amanatides & Woo voxel traversal: один шаг на пересечённый блок, без
    // floor() на каждой итерации и без создания VoxelShape.
    private static boolean occluded(double tx, double ty, double tz, double stopBefore) {
        MinecraftClient mc = MinecraftClient.getInstance();
        World world = mc.world;
        if (world == null) {
            return false;
        }
        double dx = tx - camX;
        double dy = ty - camY;
        double dz = tz - camZ;
        double lenSq = dx * dx + dy * dy + dz * dz;
        if (lenSq < OCCLUSION_MIN_DIST || lenSq > OCCLUSION_MAX_DIST || rayBudget <= 0) {
            return false;
        }
        rayBudget--;
        double len = Math.sqrt(lenSq);
        double reach = len - stopBefore;
        if (reach <= 1.0) {
            return false;
        }
        dx /= len;
        dy /= len;
        dz /= len;

        int x = MathHelper.floor(camX);
        int y = MathHelper.floor(camY);
        int z = MathHelper.floor(camZ);
        int stepX = dx >= 0.0 ? 1 : -1;
        int stepY = dy >= 0.0 ? 1 : -1;
        int stepZ = dz >= 0.0 ? 1 : -1;
        double tDeltaX = dx == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
        double tDeltaY = dy == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
        double tDeltaZ = dz == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);
        double tMaxX = dx == 0.0 ? Double.POSITIVE_INFINITY
                : (dx > 0.0 ? (x + 1 - camX) : (camX - x)) / Math.abs(dx);
        double tMaxY = dy == 0.0 ? Double.POSITIVE_INFINITY
                : (dy > 0.0 ? (y + 1 - camY) : (camY - y)) / Math.abs(dy);
        double tMaxZ = dz == 0.0 ? Double.POSITIVE_INFINITY
                : (dz > 0.0 ? (z + 1 - camZ) : (camZ - z)) / Math.abs(dz);

        double t = 0.0;
        while (t < reach) {
            if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                x += stepX;
                t = tMaxX;
                tMaxX += tDeltaX;
            } else if (tMaxY <= tMaxZ) {
                y += stepY;
                t = tMaxY;
                tMaxY += tDeltaY;
            } else {
                z += stepZ;
                t = tMaxZ;
                tMaxZ += tDeltaZ;
            }
            if (t >= reach) {
                return false;
            }
            if (world.isOutOfHeightLimit(y)) {
                continue;
            }
            if (OcclusionCache.isOpaque(world, PROBE.set(x, y, z))) {
                return true;
            }
        }
        return false;
    }
}
