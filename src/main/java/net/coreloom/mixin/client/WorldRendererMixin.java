package net.coreloom.mixin.client;

import net.coreloom.memory.OcclusionCache;
import net.coreloom.render.CullingEngine;
import net.coreloom.render.RenderStats;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Shadow
    private Frustum frustum;

    @Inject(method = "setupFrustum", at = @At("TAIL"))
    private void coreloom$captureFrustum(MatrixStack matrices, Vec3d cameraPos, Matrix4f projection, CallbackInfo ci) {
        CullingEngine.setFrustum(frustum, cameraPos);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void coreloom$frameStart(MatrixStack matrices, float tickDelta, long limitTime, boolean renderBlockOutline,
                                     Camera camera, GameRenderer gameRenderer, LightmapTextureManager lightmap,
                                     Matrix4f projection, CallbackInfo ci) {
        RenderStats.frame();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void coreloom$endFrame(MatrixStack matrices, float tickDelta, long limitTime, boolean renderBlockOutline,
                                   Camera camera, GameRenderer gameRenderer, LightmapTextureManager lightmap,
                                   Matrix4f projection, CallbackInfo ci) {
        CullingEngine.endFrame();
    }

    @Inject(method = "updateBlock", at = @At("TAIL"))
    private void coreloom$invalidate(BlockView view, BlockPos pos, BlockState oldState, BlockState newState,
                                     int flags, CallbackInfo ci) {
        OcclusionCache.invalidate(pos.asLong());
    }
}
