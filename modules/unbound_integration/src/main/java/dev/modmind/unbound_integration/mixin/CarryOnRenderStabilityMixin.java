package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.client.CarryOnRenderCache;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "tschipp.carryon.client.render.CarryRenderHelper", remap = false)
public abstract class CarryOnRenderStabilityMixin {
    @Inject(method = "getRenderEntity", at = @At("HEAD"), cancellable = true)
    private static void unbound$getCachedRenderEntity(Player player, CallbackInfoReturnable<Entity> cir) {
        Entity cached = CarryOnRenderCache.getCached(player);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "getRenderEntity", at = @At("RETURN"))
    private static void unbound$cacheAndStabilizeRenderEntity(Player player, CallbackInfoReturnable<Entity> cir) {
        CarryOnRenderCache.storeAndStabilize(player, cir.getReturnValue());
    }
}
