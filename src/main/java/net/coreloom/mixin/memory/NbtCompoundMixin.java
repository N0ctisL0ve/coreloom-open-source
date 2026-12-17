package net.coreloom.mixin.memory;

import net.coreloom.memory.Interner;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(NbtCompound.class)
public abstract class NbtCompoundMixin {
    @ModifyVariable(method = "put", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private String coreloom$internKey(String key) {
        return Interner.intern(key);
    }

    @ModifyVariable(method = "putString", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private String coreloom$internStringKey(String key) {
        return Interner.intern(key);
    }

    @ModifyVariable(method = "putString", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private String coreloom$internStringValue(String value) {
        return Interner.intern(value);
    }
}
