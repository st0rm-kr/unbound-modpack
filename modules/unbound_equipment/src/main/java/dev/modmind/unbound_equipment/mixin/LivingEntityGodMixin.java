package dev.modmind.unbound_equipment.mixin;

import dev.modmind.unbound_equipment.GodGuard;
import dev.modmind.unbound_equipment.GodTarget;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, remap = false)
public abstract class LivingEntityGodMixin implements GodTarget {
    @Shadow @Final private static EntityDataAccessor<Float> DATA_HEALTH_ID;
    @Shadow public int deathTime;
    @Shadow public abstract float getMaxHealth();
    @Shadow protected abstract void dropAllDeathLoot(ServerLevel level, DamageSource source);

    @Override
    public void unbound_forceZeroHealth() {
        ((LivingEntity)(Object)this).getEntityData().set(DATA_HEALTH_ID, 0.0f);
    }

    @Override
    public void unbound_forceDropLoot(ServerLevel level, DamageSource source) {
        this.dropAllDeathLoot(level, source);
    }

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true)
    private void unbound_lockSetHealth(float health, CallbackInfo ci) {
        if (!GodGuard.isProtected(this)) return;
        float max = Math.max(20.0f, this.getMaxHealth());
        if (!Float.isFinite(health) || health < max) {
            ((LivingEntity)(Object)this).getEntityData().set(DATA_HEALTH_ID, max);
            ci.cancel();
        }
    }

    @Inject(method = "getHealth", at = @At("HEAD"), cancellable = true)
    private void unbound_lockGetHealth(CallbackInfoReturnable<Float> cir) {
        if (!GodGuard.isProtected(this)) return;
        float max = this.getMaxHealth();
        cir.setReturnValue(Float.isFinite(max) && max >= 20.0f ? max : 100.0f);
    }

    @Inject(method = "isDeadOrDying", at = @At("HEAD"), cancellable = true)
    private void unbound_neverDead(CallbackInfoReturnable<Boolean> cir) {
        if (GodGuard.isProtected(this)) cir.setReturnValue(false);
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void unbound_blockDie(DamageSource source, CallbackInfo ci) {
        if (!GodGuard.isProtected(this)) return;
        this.deathTime = 0;
        float max = Math.max(20.0f, this.getMaxHealth());
        ((LivingEntity)(Object)this).getEntityData().set(DATA_HEALTH_ID, max);
        ci.cancel();
    }

    @Inject(method = "kill", at = @At("HEAD"), cancellable = true)
    private void unbound_blockLivingKill(CallbackInfo ci) {
        if (GodGuard.isProtected(this)) ci.cancel();
    }
}
