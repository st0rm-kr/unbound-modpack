package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.core.realm.RingworldGate;
import dev.modmind.unbound_mega.core.realm.RingworldZones;
import me.moltea.unbound.progress.Progress;
import me.moltea.unbound.rocket.AddonWorlds;
import me.moltea.unbound.rocket.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hides the Ringworld addon destination from rockets, navigation charts, and ship entry
 * until the Ringworld megastructure has been completed in the Command Holotable.
 */
@Mixin(value = AddonWorlds.class, remap = false)
public abstract class RingworldAddonWorldsMixin {
    @Inject(method = "discovered", at = @At("HEAD"), cancellable = true)
    private static void unboundMega$gateRingworldDiscovered(
            World world,
            Progress progress,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (world != null && RingworldZones.DIMENSION.equals(world.dimension()) && !RingworldGate.isBuilt()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "openToShips", at = @At("HEAD"), cancellable = true)
    private static void unboundMega$gateRingworldOpenToShips(
            World world,
            Progress progress,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (world != null && RingworldZones.DIMENSION.equals(world.dimension()) && !RingworldGate.isBuilt()) {
            cir.setReturnValue(false);
        }
    }
}
