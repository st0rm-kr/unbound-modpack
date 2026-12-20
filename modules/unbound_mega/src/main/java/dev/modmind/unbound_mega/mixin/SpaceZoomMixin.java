package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace;
import me.moltea.unbound.client.space.SpaceZoom;
import me.moltea.unbound.space.SpaceMap;
import me.moltea.unbound.space.ShipEntity;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=SpaceZoom.class,remap=false)
abstract class SpaceZoomMixin {
    @Inject(method="kind",at=@At("HEAD"),cancellable=true)
    private static void megaKind(SpaceMap.Body body,ShipEntity ship,CallbackInfoReturnable<Component> cir) {
        var value=UnboundNativeSpace.kind(body);
        if(value!=null) cir.setReturnValue(value);
    }

    @Inject(method="verdict",at=@At("HEAD"),cancellable=true)
    private static void megaVerdict(ShipEntity ship,SpaceMap.Body body,double distance,CallbackInfoReturnable<Object[]> cir) {
        var value=UnboundNativeSpace.verdict(body,ship,distance);
        if(value!=null) cir.setReturnValue(value);
    }
}
