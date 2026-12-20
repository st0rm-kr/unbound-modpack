package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace;
import me.moltea.unbound.client.space.ShipTargets;
import java.util.List;
import me.moltea.unbound.space.SpaceMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=ShipTargets.class,remap=false)
abstract class ShipTargetsMixin {
    @Inject(method="candidates",at=@At("RETURN"),cancellable=true)
    private static void megaTargets(ClientLevel level,CallbackInfoReturnable<List<SpaceMap.Body>> cir) {
        cir.setReturnValue(UnboundNativeSpace.candidates(level,cir.getReturnValue()));
    }

    @Inject(method="hovered",at=@At("RETURN"),cancellable=true)
    private static void megaHovered(CallbackInfoReturnable<SpaceMap.Body> cir) {
        var picked=UnboundNativeSpace.hover(cir.getReturnValue());
        if(picked!=cir.getReturnValue()) cir.setReturnValue(picked);
    }
}
