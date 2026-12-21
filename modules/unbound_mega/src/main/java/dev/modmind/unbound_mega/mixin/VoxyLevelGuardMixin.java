package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.dh.VoxyRenderGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restores Voxy's enableRendering flag BEFORE Iris prepares the new planetary dimension's shader pipeline
 * when leaving Unbound space/megastructure dimensions, so Voxy's MixinMatrixUniforms registers vxModelView,
 * vxModelViewInv, and vxProjInv for every Voxy-enabled shaderpack (Solas, Complementary, Bliss) without errors.
 */
@Mixin(value = Minecraft.class, priority = 500)
public abstract class VoxyLevelGuardMixin {
    @Inject(method = "setLevel", at = @At("HEAD"))
    private void unboundMega$syncVoxyBeforeIrisPipeline(
            ClientLevel level,
            ReceivingLevelScreen.Reason reason,
            CallbackInfo ci
    ) {
        if (level == null) {
            dev.modmind.unbound_mega.core.travel.TravelNetwork.view = new net.minecraft.nbt.CompoundTag();
        }
        VoxyRenderGuard.onLevelChange(level);
    }

    @Inject(method = "updateLevelInEngines", at = @At("HEAD"))
    private void unboundMega$syncVoxyBeforeEngineReload(ClientLevel level, CallbackInfo ci) {
        VoxyRenderGuard.onLevelChange(level);
    }
}
