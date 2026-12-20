package dev.modmind.unbound_integration.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mirrors NeoForge's stencil attachment state from Minecraft's mainRenderTarget onto
 * MetalUpscaler's scaled lowTarget. Without this, fullTarget uses GL_DEPTH32F_STENCIL8
 * while lowTarget defaults to GL_DEPTH_COMPONENT24, triggering per-frame
 * GL_INVALID_FRAMEBUFFER_OPERATION and GL_INVALID_OPERATION ("Depth formats do not match")
 * under Iris Shaders + Voxy + DLSS.
 */
@Pseudo
@Mixin(targets = "com.metalupscaler.render.RenderScaler", remap = false)
public abstract class MetalUpscalerStencilCompatMixin {
    private static final Logger UNBOUND_LOGGER = LoggerFactory.getLogger("UnboundIntegration/MetalUpscalerCompat");

    @Inject(method = "beginWorld", at = @At("RETURN"), require = 0)
    private static void unbound$syncStencilFormatWithFullTarget(
            RenderTarget fullTarget, CallbackInfoReturnable<RenderTarget> cir) {
        RenderTarget low = cir.getReturnValue();
        if (low != null && fullTarget != null
                && fullTarget.isStencilEnabled() && !low.isStencilEnabled()) {
            low.enableStencil();
            low.setFilterMode(9729);
            low.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
            low.clear(Minecraft.ON_OSX);
            low.bindWrite(true);
            RenderSystem.viewport(0, 0, low.width, low.height);
            UNBOUND_LOGGER.info("Enabled stencil depth format on MetalUpscaler lowTarget ({}x{}) to match mainRenderTarget.",
                    low.width, low.height);
        }
    }
}
