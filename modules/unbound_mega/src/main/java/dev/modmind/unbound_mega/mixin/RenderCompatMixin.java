package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.realm.RingworldZones;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "me.moltea.unbound.client.RenderCompat", remap = false)
abstract class RenderCompatMixin {
    @Shadow public static boolean plainSkies;
    @Shadow private static java.util.Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, Object> PLAIN_IDS;

    @Inject(method = "plain", at = @At("HEAD"), cancellable = true)
    private static void megaPlainSky(ClientLevel level, CallbackInfoReturnable<Boolean> cir) {
        if (level != null && (level.dimension() == OrbitalZones.DIMENSION || level.dimension() == RingworldZones.DIMENSION)) {
            // Run full Iris shaderpack whenever the active pack supports world_unbound_space
            // (ComplementaryUnbound, Photon, Bliss-Voxy, Solas). Unpatched packs cleanly fall back
            // to Unbound's plainSkies pipeline to prevent Hall-of-Mirrors ghosting!
            if (dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.activeShaderSupportsMegaSpace()) {
                if (PLAIN_IDS != null) {
                    PLAIN_IDS.remove(OrbitalZones.DIMENSION);
                    PLAIN_IDS.remove(RingworldZones.DIMENSION);
                }
                cir.setReturnValue(false);
            } else {
                cir.setReturnValue(plainSkies);
            }
        }
    }

    @Inject(method = "plainPipeline", at = @At("HEAD"), cancellable = true)
    private static void megaPlainPipeline(Object dimensionId, CallbackInfoReturnable<Object> cir) {
        if (dimensionId != null) {
            String idStr = dimensionId.toString();
            if ((idStr.contains("orbital_space") || idStr.contains("ringworld"))
                    && dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.activeShaderSupportsMegaSpace()) {
                if (PLAIN_IDS != null) {
                    PLAIN_IDS.remove(OrbitalZones.DIMENSION);
                    PLAIN_IDS.remove(RingworldZones.DIMENSION);
                }
                cir.setReturnValue(null);
            }
        }
    }
}
