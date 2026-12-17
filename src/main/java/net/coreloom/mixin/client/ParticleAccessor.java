package net.coreloom.mixin.client;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Particle.class)
public interface ParticleAccessor {
    @Accessor("x")
    double coreloom$x();

    @Accessor("y")
    double coreloom$y();

    @Accessor("z")
    double coreloom$z();
}
