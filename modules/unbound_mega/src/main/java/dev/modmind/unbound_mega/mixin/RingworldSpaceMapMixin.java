package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.MegaAddon;
import dev.modmind.unbound_mega.core.realm.RingworldGate;
import me.moltea.unbound.progress.Progress;
import me.moltea.unbound.space.SpaceMap;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents ships from landing on or treating the Ringworld SpaceBody as landable
 * until the Ringworld megastructure is commissioned and completed.
 */
@Mixin(value = SpaceMap.class, remap = false)
public abstract class RingworldSpaceMapMixin {
    @Inject(
            method = "landable(Lme/moltea/unbound/space/SpaceMap$Body;Lme/moltea/unbound/progress/Progress;Z)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void unboundMega$gateRingworldLandingProgress(
            SpaceMap.Body body,
            Progress progress,
            boolean creative,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (body != null && MegaAddon.isRingworldBody(body.id(), body.center()) && !RingworldGate.isBuilt()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "landable(Lme/moltea/unbound/space/SpaceMap$Body;Lnet/minecraft/world/entity/player/Player;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void unboundMega$gateRingworldLandingPlayer(
            SpaceMap.Body body,
            Player player,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (body != null && MegaAddon.isRingworldBody(body.id(), body.center()) && !RingworldGate.isBuilt(player)) {
            cir.setReturnValue(false);
        }
    }
}
