package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace;
import java.util.List;
import me.moltea.unbound.client.space.StationSky;
import me.moltea.unbound.space.SpaceMap;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StationSky.class, remap = false)
abstract class StationSkyMixin {
    @Inject(method = "targets", at = @At("RETURN"), cancellable = true)
    private static void megaStations(ClientLevel level, CallbackInfoReturnable<List<SpaceMap.Body>> cir) {
        cir.setReturnValue(UnboundNativeSpace.candidates(level, cir.getReturnValue()));
    }
}
