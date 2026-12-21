package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.MegaAddon;
import dev.modmind.unbound_mega.core.realm.RingworldGate;
import me.moltea.unbound.progress.Progress;
import me.moltea.unbound.space.SpaceMap;
import me.moltea.unbound.space.realm.RealmSpaces;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Conceals the Ringworld SpaceBody from Unbound's System Map (F8) and space navigation
 * until the Ringworld megastructure is completed.
 */
@Mixin(value = RealmSpaces.class, remap = false)
public abstract class RingworldConcealMixin {
    @Inject(method = "concealed", at = @At("HEAD"), cancellable = true)
    private static void unboundMega$concealUnbuiltRingworld(
            SpaceMap.Body body,
            Progress progress,
            Vec3 eye,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (body != null && MegaAddon.isRingworldBody(body.id(), body.center()) && !RingworldGate.isClientBuilt()) {
            cir.setReturnValue(true);
        }
    }
}
