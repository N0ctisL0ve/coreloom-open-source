package net.coreloom.mixin.client;

import net.coreloom.Coreloom;
import net.coreloom.config.CoreloomConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Particle.class)
public abstract class ParticleMixin {
    @Shadow
    protected double x;
    @Shadow
    protected double y;
    @Shadow
    protected double z;
    @Shadow
    protected int age;
    @Shadow
    protected int maxAge;
    @Shadow
    protected boolean dead;

    // Дальняя частица всё равно за фрустумом/туманом: пропускаем интеграцию,
    // коллизии и пересчёт освещения, но стареем, чтобы она штатно исчезла.
    // Позиция камеры берётся из сущности игрока (поток тиков), без общих
    // с render thread полей.
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void coreloom$skipFarTick(CallbackInfo ci) {
        CoreloomConfig cfg = Coreloom.cfg();
        int dist = cfg.particleTickDistance;
        if (dist <= 0) {
            return;
        }
        Entity camera = MinecraftClient.getInstance().getCameraEntity();
        if (camera == null) {
            return;
        }
        double dx = x - camera.getX();
        double dy = y - camera.getEyeY();
        double dz = z - camera.getZ();
        if (dx * dx + dy * dy + dz * dz <= (double) dist * dist) {
            return;
        }
        age++;
        if (age >= maxAge) {
            dead = true;
        }
        ci.cancel();
    }
}
