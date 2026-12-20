package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace;
import me.moltea.unbound.client.space.SystemMapScreen;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=SystemMapScreen.class,remap=false)
abstract class SystemMapMixin {
    @Shadow @Final private ResourceKey<Level> space;

    @Shadow private static String idOf(me.moltea.unbound.space.SpaceMap.Body body) { throw new AssertionError(); }

    @Inject(method="gather",at=@At("RETURN"))
    private void megaMap(CallbackInfoReturnable<List<Object>> cir) {
        UnboundNativeSpace.gather(space,cir.getReturnValue(),SystemMapMixin::idOf);
    }
}
