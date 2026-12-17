package net.coreloom.mixin.memory;

import net.coreloom.memory.Interner;
import net.minecraft.nbt.NbtString;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(NbtString.class)
public abstract class NbtStringMixin {
    @ModifyVariable(method = "of", at = @At("HEAD"), argsOnly = true)
    private static String coreloom$internValue(String value) {
        return Interner.intern(value);
    }
}
