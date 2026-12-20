package dev.modmind.unbound_integration.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes every unique food eaten count as 1 achieved milestone with no upper cap.
 */
@Pseudo
@Mixin(targets = "com.cazsius.solcarrot.tracking.ProgressInfo", remap = false)
public abstract class SolCarrotProgressInfoMixin {
    @Shadow
    @Final
    public int foodsEaten;

    @Inject(method = "hasReachedMax", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$neverReachMax(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }

    @Inject(method = "milestonesAchieved", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$everyFoodIsMilestone(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(this.foodsEaten);
    }

    @Inject(method = "nextMilestone", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$nextFoodMilestone(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(this.foodsEaten + 1);
    }

    @Inject(method = "foodsUntilNextMilestone", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$alwaysOneFoodAway(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(1);
    }
}
