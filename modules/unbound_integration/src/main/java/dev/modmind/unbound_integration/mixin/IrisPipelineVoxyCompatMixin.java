package dev.modmind.unbound_integration.mixin;

import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;

/**
 * Prevents "IllegalStateException: Tried to use destroyed RenderTargets" when maximizing or
 * toggling fullscreen while a GUI (such as the ESC pause menu) is open with Iris + Roxy/Voxy +
 * MetalUpscaler (DLSS) active.
 *
 * Root cause: MetalUpscaler's IrisCompat.rebuildPipeline() invokes
 * PipelineManager.destroyPipeline() directly on resolution change, bypassing Iris.reload().
 * Roxy only hooks Iris.reload() to shut down Voxy before Iris destroys its RenderTargets, so
 * Voxy's old IrisVoxyRenderPipeline stays live during Roxy's 500ms deferred reload window and
 * crashes on the very next rendered frame behind the pause menu.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.PipelineManager", remap = false)
public abstract class IrisPipelineVoxyCompatMixin {
    @Unique
    private static final Logger UNBOUND_LOGGER = LoggerFactory.getLogger("UnboundIntegration/IrisVoxyCompat");
    @Unique
    private static final ThreadLocal<Boolean> UNBOUND_RETIRED_VOXY = new ThreadLocal<>();

    @Unique
    private static boolean unbound$resolved;
    @Unique
    private static Method unbound$roxyBeginIrisReload;
    @Unique
    private static Method unbound$roxyFinishIrisReload;
    @Unique
    private static Method unbound$voxyGetRenderSystem;
    @Unique
    private static Method unbound$voxyShutdownRenderer;

    @Unique
    private static Class<?> unbound$findClass(String name) {
        ClassLoader[] direct = {
                IrisPipelineVoxyCompatMixin.class.getClassLoader(),
                Thread.currentThread().getContextClassLoader(),
                ClassLoader.getSystemClassLoader()
        };
        for (ClassLoader cl : direct) {
            if (cl == null) continue;
            try {
                return Class.forName(name, false, cl);
            } catch (Throwable ignored) {}
        }
        ModuleLayer layer = IrisPipelineVoxyCompatMixin.class.getModule().getLayer();
        if (layer != null) {
            for (ModuleLayer parent : layer.parents()) {
                for (Module m : parent.modules()) {
                    ClassLoader cl = m.getClassLoader();
                    if (cl == null) continue;
                    try {
                        return Class.forName(name, false, cl);
                    } catch (Throwable ignored) {}
                }
            }
        }
        return null;
    }

    @Unique
    private static void unbound$resolveHooks(Object levelRenderer) {
        if (unbound$resolved) return;
        unbound$resolved = true;
        try {
            Class<?> roxyCompat = unbound$findClass("net.rasanovum.roxy.compat.RoxyVoxyRendererReloadCompat");
            if (roxyCompat != null) {
                unbound$roxyBeginIrisReload = roxyCompat.getMethod("beginIrisReload");
                unbound$roxyFinishIrisReload = roxyCompat.getMethod("finishIrisReload");
            }
        } catch (Throwable ignored) {
            unbound$roxyBeginIrisReload = null;
            unbound$roxyFinishIrisReload = null;
        }
        if (levelRenderer != null) {
            try {
                unbound$voxyGetRenderSystem = levelRenderer.getClass().getMethod("voxy$getRenderSystem");
                unbound$voxyShutdownRenderer = levelRenderer.getClass().getMethod("voxy$shutdownRenderer");
            } catch (Throwable ignored) {
                unbound$voxyGetRenderSystem = null;
                unbound$voxyShutdownRenderer = null;
            }
        }
    }

    @Inject(method = "destroyPipeline", at = @At("HEAD"), require = 0)
    private void unbound$retireVoxyBeforeDestroyPipeline(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.levelRenderer == null) return;
        unbound$resolveHooks(mc.levelRenderer);
        if (unbound$voxyGetRenderSystem == null) return;

        try {
            Object renderSystem = unbound$voxyGetRenderSystem.invoke(mc.levelRenderer);
            if (renderSystem == null) {
                // Already retired (e.g. by Roxy's own Iris.reload() hook).
                return;
            }
            if (unbound$roxyBeginIrisReload != null && unbound$roxyFinishIrisReload != null) {
                UNBOUND_RETIRED_VOXY.set(Boolean.TRUE);
                unbound$roxyBeginIrisReload.invoke(null);
                UNBOUND_LOGGER.info("Retired active Voxy renderer before direct Iris PipelineManager.destroyPipeline() (resize/fullscreen compat).");
            } else if (unbound$voxyShutdownRenderer != null) {
                unbound$voxyShutdownRenderer.invoke(mc.levelRenderer);
                UNBOUND_LOGGER.info("Shut down active Voxy renderer before direct Iris PipelineManager.destroyPipeline().");
            }
        } catch (Throwable t) {
            UNBOUND_RETIRED_VOXY.remove();
            UNBOUND_LOGGER.warn("Failed to retire Voxy renderer before Iris PipelineManager.destroyPipeline()", t);
        }
    }

    @Inject(method = "destroyPipeline", at = @At("RETURN"), require = 0)
    private void unbound$scheduleVoxyReloadAfterDestroyPipeline(CallbackInfo ci) {
        if (!Boolean.TRUE.equals(UNBOUND_RETIRED_VOXY.get())) return;
        UNBOUND_RETIRED_VOXY.remove();
        if (unbound$roxyFinishIrisReload == null) return;
        try {
            unbound$roxyFinishIrisReload.invoke(null);
        } catch (Throwable t) {
            UNBOUND_LOGGER.warn("Failed to finish Roxy Iris reload after PipelineManager.destroyPipeline()", t);
        }
    }
}
