package net.coreloom.mixin.world;

import net.coreloom.util.Stats;
import net.coreloom.world.TickThrottle;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
    @Inject(method = "tickNewAi", at = @At("HEAD"), cancellable = true)
    private void coreloom$throttleAi(CallbackInfo ci) {
        MobEntity mob = (MobEntity) (Object) this;
        if (TickThrottle.skip(mob)) {
            Stats.THROTTLED_TICKS.incrementAndGet();
            ci.cancel();
        }
    }
}
