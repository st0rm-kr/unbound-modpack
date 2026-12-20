package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace;
import me.moltea.unbound.client.space.aboard.DeckSky;
import me.moltea.unbound.mc.render.SkyLook;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DeckSky.class, remap = false)
abstract class DeckSkyMixin {
    @Inject(method = "skyOf", at = @At("HEAD"), cancellable = true)
    private static void megaSkyOf(ClientLevel level, CallbackInfoReturnable<ResourceKey<Level>> cir) {
        var space = UnboundNativeSpace.space(level);
        if (space != null) cir.setReturnValue(space);
    }

    @Inject(method = "adjust", at = @At("HEAD"), cancellable = true)
    private static void megaAdjust(ClientLevel level, Camera camera, SkyLook look, CallbackInfo ci) {
        if (UnboundNativeSpace.space(level) != null) {
            look.skyColor(new org.joml.Vector3f(0f, 0f, 0f));
            look.darkDisc(false);
            look.starBrightness(0f);
            ci.cancel();
        }
    }
}
