package dev.modmind.unbound_integration.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Changes SOLCarrot's milestone HP multiplier from 2 (1 full heart = 2 HP) to 1 (1 HP = half heart = 1 滴血)
 * so every new unique food eaten immediately adds +1.0 max HP with no upper cap.
 */
@Pseudo
@Mixin(targets = "com.cazsius.solcarrot.tracking.MaxHealthHandler", remap = false)
public abstract class SolCarrotMaxHealthMixin {
    @ModifyConstant(method = "updateFoodHPModifier", constant = @Constant(intValue = 2, ordinal = 1), require = 0)
    private static int unbound$oneHpPerNewFood(int original) {
        return 1;
    }
}
