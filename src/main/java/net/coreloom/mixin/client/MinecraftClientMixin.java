package net.coreloom.mixin.client;

import net.coreloom.CoreloomClient;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "stop", at = @At("HEAD"))
    private void coreloom$shutdown(CallbackInfo ci) {
        CoreloomClient.shutdown();
    }
}
