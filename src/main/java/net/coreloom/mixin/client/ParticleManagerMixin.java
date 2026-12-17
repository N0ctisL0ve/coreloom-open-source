package net.coreloom.mixin.client;

import net.coreloom.Coreloom;
import net.coreloom.render.CullingEngine;
import net.coreloom.util.Stats;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.ParticleTextureSheet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.Queue;

@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {
    @Shadow
    @Final
    private Map<ParticleTextureSheet, Queue<Particle>> particles;

    @Shadow
    @Final
    private Queue<Particle> newParticles;

    private static final long ACTIVE_TTL_NS = 50_000_000L;
    private static volatile long coreloom$activeStamp;
    private static volatile int coreloom$activeCached;

    @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void coreloom$cull(Particle particle, CallbackInfo ci) {
        ParticleAccessor pos = (ParticleAccessor) (Object) particle;
        double x = pos.coreloom$x();
        double y = pos.coreloom$y();
        double z = pos.coreloom$z();
        if (!CullingEngine.particleVisible(x, y, z)) {
            ci.cancel();
            return;
        }
        int cap = Coreloom.cfg().maxParticles;
        if (cap > 0 && CullingEngine.particleDistSq(x, y, z) > 576.0 && active() >= cap) {
            Stats.CULLED_PARTICLES.incrementAndGet();
            ci.cancel();
        }
    }

    // Суммировать все очереди частиц на каждый спавн слишком дорого, поэтому
    // пересчитываем их не чаще раза в 50 мс.
    private int active() {
        long now = System.nanoTime();
        if (now - coreloom$activeStamp < ACTIVE_TTL_NS) {
            return coreloom$activeCached;
        }
        int n = newParticles.size();
        for (Queue<Particle> queue : particles.values()) {
            n += queue.size();
        }
        coreloom$activeCached = n;
        coreloom$activeStamp = now;
        return n;
    }
}
