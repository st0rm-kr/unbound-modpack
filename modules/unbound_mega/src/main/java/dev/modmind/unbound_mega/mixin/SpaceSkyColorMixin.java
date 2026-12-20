package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.realm.RingworldZones;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
abstract class SpaceSkyColorMixin {
    @Inject(method = "getSkyColor", at = @At("HEAD"), cancellable = true)
    private void megaDeepSpaceSkyColor(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        var dim = ((ClientLevel) (Object) this).dimension();
        if (dim == OrbitalZones.DIMENSION || dim == RingworldZones.DIMENSION) {
            cir.setReturnValue(Vec3.ZERO);
        }
    }
}
