package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.compat.DysonRailEjectorCompatHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restores client-side progress and turret angle synchronization on Dyson Cube Project's
 * EM Rail Ejector so charging electric arcs, firing sound, and smooth turret rotation
 * work reliably in both singleplayer and multiplayer.
 */
@Pseudo
@Mixin(targets = "com.buuz135.dysoncubeproject.block.tile.EMRailEjectorBlockEntity", remap = false)
public abstract class DysonRailEjectorSyncMixin {
    @Unique
    private int unbound$lastSyncedProgress = -1;

    @Unique
    private float unbound$lastSyncedYaw = Float.NaN;

    @Unique
    private float unbound$lastSyncedPitch = Float.NaN;

    @Inject(method = "onTickWork", at = @At("TAIL"), require = 0)
    private void unbound$syncProgressOnWork(CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        DysonRailEjectorCompatHelper.syncProgress(self);
        this.unbound$lastSyncedProgress = DysonRailEjectorCompatHelper.getProgress(self);
    }

    @Inject(
            method = "serverTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
            at = @At("TAIL"),
            require = 0)
    private void unbound$syncStateOnServerTick(
            Level level, BlockPos pos, BlockState state, BlockEntity be, CallbackInfo ci) {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockEntity self = (BlockEntity) (Object) this;

        int progress = DysonRailEjectorCompatHelper.getProgress(self);
        if (progress != this.unbound$lastSyncedProgress) {
            this.unbound$lastSyncedProgress = progress;
            DysonRailEjectorCompatHelper.syncProgress(self);
        }

        float yaw = DysonRailEjectorCompatHelper.getCurrentYaw(self);
        float pitch = DysonRailEjectorCompatHelper.getCurrentPitch(self);
        boolean yawChanged = Float.isNaN(this.unbound$lastSyncedYaw) || Math.abs(yaw - this.unbound$lastSyncedYaw) >= 0.25f;
        boolean pitchChanged = Float.isNaN(this.unbound$lastSyncedPitch) || Math.abs(pitch - this.unbound$lastSyncedPitch) >= 0.25f;
        if ((yawChanged || pitchChanged) && (level.getGameTime() & 1L) == 0L) {
            this.unbound$lastSyncedYaw = yaw;
            this.unbound$lastSyncedPitch = pitch;
            DysonRailEjectorCompatHelper.syncAngle(self, yaw, pitch, yawChanged, pitchChanged);
        }
    }
}
