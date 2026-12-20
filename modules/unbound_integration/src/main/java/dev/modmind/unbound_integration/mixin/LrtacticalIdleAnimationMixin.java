package dev.modmind.unbound_integration.mixin;

import net.neoforged.neoforge.common.NeoForgeConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents lrtactical's IdleAnimationHandler from calling LivingEntity.onClimbable() ->
 * CommonHooks.isLivingOnLadder() while NeoForge's server config is unloaded during world
 * shutdown or disconnect transitions.
 */
@Pseudo
@Mixin(targets = "me.xjqsh.lrtactical.compat.player_animator.IdleAnimationHandler", remap = false)
public abstract class LrtacticalIdleAnimationMixin {
    @Inject(method = "onClientTick", at = @At("HEAD"), cancellable = true, require = 0)
    private static void unbound$guardUnloadedServerConfig(CallbackInfo ci) {
        try {
            NeoForgeConfig.SERVER.fullBoundingBoxLadders.get();
        } catch (IllegalStateException unloaded) {
            ci.cancel();
        }
    }
}
