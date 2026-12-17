package net.coreloom.mixin.client;

import net.coreloom.render.CullingEngine;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void coreloom$cullBlockEntity(BlockEntity blockEntity, float tickDelta, MatrixStack matrices,
                                          VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (!CullingEngine.blockEntityVisible(blockEntity)) {
            ci.cancel();
        }
    }
}
