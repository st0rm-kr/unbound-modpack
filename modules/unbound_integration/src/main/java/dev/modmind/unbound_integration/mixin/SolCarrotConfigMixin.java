package dev.modmind.unbound_integration.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Uncaps Spice of Life: Carrot Edition so every single unique food counts immediately
 * with no upper milestone limit and 0 minimum hunger requirement.
 */
@Pseudo
@Mixin(targets = "com.cazsius.solcarrot.SOLCarrotConfig", remap = false)
public abstract class SolCarrotConfigMixin {
    @Inject(method = "getHeartsPerMilestone", at = @At("HEAD"), cancellable = true, require = 0)
    private static void unbound$oneUnitPerFood(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(1);
    }

    @Inject(method = "getMinimumFoodValue", at = @At("HEAD"), cancellable = true, require = 0)
    private static void unbound$allowAllFoods(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(0);
    }

    @Inject(method = "milestone", at = @At("HEAD"), cancellable = true, require = 0)
    private static void unbound$linearMilestone(int index, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Math.max(1, index + 1));
    }

    @Inject(method = "getMilestoneCount", at = @At("HEAD"), cancellable = true, require = 0)
    private static void unbound$uncappedMilestoneCount(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(9999);
    }

    @Inject(method = "highestMilestone", at = @At("HEAD"), cancellable = true, require = 0)
    private static void unbound$uncappedHighestMilestone(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(9999);
    }
}
