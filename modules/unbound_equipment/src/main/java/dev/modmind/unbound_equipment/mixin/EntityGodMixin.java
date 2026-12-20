package dev.modmind.unbound_equipment.mixin;

import dev.modmind.unbound_equipment.GodGuard;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, remap = false)
public abstract class EntityGodMixin {
    @Inject(method = "kill", at = @At("HEAD"), cancellable = true)
    private void unbound_blockEntityKill(CallbackInfo ci) {
        if (GodGuard.isProtected(this)) ci.cancel();
    }

    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void unbound_blockForceRemove(Entity.RemovalReason reason, CallbackInfo ci) {
        if (GodGuard.isProtected(this)
                && (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED)) {
            ci.cancel();
        }
    }

    @Inject(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), cancellable = true)
    private void unbound_blockCorruptVelocity(Vec3 motion, CallbackInfo ci) {
        if (GodGuard.isProtected(this) && GodGuard.isCorruptVelocity(motion)) {
            ci.cancel();
        }
    }

    @Inject(method = "setPosRaw", at = @At("HEAD"), cancellable = true)
    private void unbound_blockCorruptTeleport(double x, double y, double z, CallbackInfo ci) {
        if (GodGuard.isProtected(this) && GodGuard.isCorruptCoord(x, y, z)) {
            ci.cancel();
        }
    }
}
