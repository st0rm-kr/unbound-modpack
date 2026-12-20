package dev.modmind.unbound_mega.compat.create;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.modmind.unbound_mega.client.render.SciFiMachineRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class RotorRenderer implements BlockEntityRenderer<Turbine.Rotor> {
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Turbine.type.get(), context -> new RotorRenderer());
    }

    @Override
    public AABB getRenderBoundingBox(Turbine.Rotor rotor) {
        return new AABB(rotor.getBlockPos()).inflate(4.0);
    }

    @Override
    public int getViewDistance() {
        return 144;
    }

    @Override
    public void render(Turbine.Rotor rotor, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        double ticks = rotor.getLevel().getGameTime() + (double) partial;
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        if (rotor.getBlockState().hasProperty(Turbine.AXIS)
                && rotor.getBlockState().getValue(Turbine.AXIS) == net.minecraft.core.Direction.Axis.Z) {
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(90f));
        }
        SciFiMachineRenderer.stressTurbine(pose, buffers, ticks, rotor.getGeneratedSpeed(), light, overlay, true);
        pose.popPose();
    }
}
