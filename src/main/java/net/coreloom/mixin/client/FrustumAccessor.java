package net.coreloom.mixin.client;

import net.minecraft.client.render.Frustum;
import org.joml.FrustumIntersection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Vanilla only exposes {@code isVisible(Box)}, which forces an allocation per
 * entity/particle. These accessors let Coreloom test raw AABBs instead.
 */
@Mixin(Frustum.class)
public interface FrustumAccessor {
    @Accessor("frustumIntersection")
    FrustumIntersection coreloom$intersection();

    @Accessor("x")
    double coreloom$offsetX();

    @Accessor("y")
    double coreloom$offsetY();

    @Accessor("z")
    double coreloom$offsetZ();
}
