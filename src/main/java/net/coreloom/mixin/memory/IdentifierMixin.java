package net.coreloom.mixin.memory;

import net.coreloom.memory.Interner;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Identifier.class)
public abstract class IdentifierMixin {
    @ModifyVariable(method = "<init>(Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/util/Identifier$ExtraData;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static String coreloom$internNamespace(String namespace) {
        return Interner.intern(namespace);
    }

    @ModifyVariable(method = "<init>(Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/util/Identifier$ExtraData;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static String coreloom$internPath(String path) {
        return Interner.intern(path);
    }
}
