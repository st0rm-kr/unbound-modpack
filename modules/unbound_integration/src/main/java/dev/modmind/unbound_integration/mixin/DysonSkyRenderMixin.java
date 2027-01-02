package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.client.DysonSkyRenderHelper;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces Dyson Cube Project's custom-shader SkyRender (incompatible with Iris shaderpacks
 * and suffering from a holoHex/dysonSun endBatch mismatch) with an Iris-safe geometric
 * hexagonal Dyson shield renderer aligned to both Vanilla and Iris sunPathRotation.
 */
@Pseudo
@Mixin(targets = "com.buuz135.dysoncubeproject.client.render.SkyRender", remap = false)
public abstract class DysonSkyRenderMixin {
    @Inject(
            method = "onRenderStage(Lnet/neoforged/neoforge/client/event/RenderLevelStageEvent;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private static void unbound$renderShaderSafeDysonSky(RenderLevelStageEvent event, CallbackInfo ci) {
        if (event == null) {
            return;
        }
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY) {
            // Suppress broken upstream HOLO_HEX / mismatched endBatch(dysonSun()) render
            ci.cancel();
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            DysonSkyRenderHelper.renderDysonSky(event);
            ci.cancel();
        }
    }
}
