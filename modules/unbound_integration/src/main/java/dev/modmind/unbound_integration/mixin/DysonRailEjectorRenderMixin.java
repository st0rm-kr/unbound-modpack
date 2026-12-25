package dev.modmind.unbound_integration.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.modmind.unbound_integration.client.DysonRailEjectorRenderHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the custom-shader/broken-QUADS railgun discharge VFX in Dyson Cube Project with
 * an Iris-shaderpack-compatible RenderType.lightning() beam, charging plasma arcs, shockwave
 * rings, and smooth accelerating projectile, and expands the render bounding box so skyward
 * beams are never frustum-culled.
 */
@Pseudo
@Mixin(targets = "com.buuz135.dysoncubeproject.client.tile.EMRailEjectorRender", remap = false)
public abstract class DysonRailEjectorRenderMixin {
    @Inject(
            method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void unbound$renderShaderSafeRailgun(
            BlockEntity tile,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci) {
        if (DysonRailEjectorRenderHelper.renderRailEjector(
                tile, partialTick, poseStack, bufferSource, packedLight, packedOverlay)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "getRenderBoundingBox(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/world/phys/AABB;",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void unbound$expandRenderBounds(BlockEntity tile, CallbackInfoReturnable<AABB> cir) {
        if (tile != null) {
            cir.setReturnValue(new AABB(tile.getBlockPos()).inflate(200.0));
        }
    }
}
