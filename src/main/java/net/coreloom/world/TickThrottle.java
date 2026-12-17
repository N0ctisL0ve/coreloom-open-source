package net.coreloom.world;

import net.coreloom.Coreloom;
import net.coreloom.config.CoreloomConfig;
import net.coreloom.util.Compat;
import net.coreloom.util.PlayerSnapshot;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;

public final class TickThrottle {
    private static final int COMBAT_GRACE = 100;

    private TickThrottle() {
    }

    // Работает и на серверном потоке в одиночной игре, и на клиентских копиях мобов:
    // расстояние берётся из снимка игрока, мир моба только сравнивается по измерению.
    public static boolean skip(MobEntity mob) {
        CoreloomConfig cfg = Coreloom.cfg();
        if (!cfg.entityThrottle || Compat.LITHIUM) {
            return false;
        }
        RegistryKey<World> dim = PlayerSnapshot.dimension();
        if (dim == null || !dim.equals(mob.getWorld().getRegistryKey())) {
            return false;
        }
        if (engaged(mob, cfg)) {
            return false;
        }
        double distSq = PlayerSnapshot.distSq(mob.getX(), mob.getY(), mob.getZ());
        double near = cfg.nearDistance;
        if (distSq < near * near) {
            return false;
        }
        double far = cfg.throttleDistance;
        int stride = distSq > far * far ? 8 : 4;
        return ((mob.age + mob.getId()) & (stride - 1)) != 0;
    }

    // Боссы, именованные, привязанные и любые мобы в бою или недавно получившие
    // урон тикают без прореживания, иначе ломается агро и анимация атаки.
    private static boolean engaged(MobEntity mob, CoreloomConfig cfg) {
        if (cfg.protectBosses && (mob.getType() == EntityType.WITHER
                || mob.getType() == EntityType.ENDER_DRAGON
                || mob.getType() == EntityType.WARDEN)) {
            return true;
        }
        if (mob.hasCustomName() || mob.isPersistent() || mob.isLeashed()) {
            return true;
        }
        if (mob.getTarget() != null || mob.getAttacker() != null) {
            return true;
        }
        if (mob.hurtTime > 0 || mob.deathTime > 0) {
            return true;
        }
        if (mob.age - mob.getLastAttackedTime() < COMBAT_GRACE || mob.age - mob.getLastAttackTime() < COMBAT_GRACE) {
            return true;
        }
        if (!mob.getPassengerList().isEmpty() || mob.hasVehicle()) {
            return true;
        }
        return false;
    }
}
