package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.modmind.unbound_mega.machine.ElevatorCabinEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class ElevatorCabinEntityRenderer extends EntityRenderer<ElevatorCabinEntity> {
    ElevatorCabinEntityRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public ResourceLocation getTextureLocation(ElevatorCabinEntity entity) {
        return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;
    }
    @Override public void render(ElevatorCabinEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        float speed=(float)(entity.getY()-entity.yo);
        SurfaceMegaRenderer.cabin(pose,buffers,entity.tickCount+partial,speed,light,OverlayTexture.NO_OVERLAY,!ShaderPass.SHADOW.getAsBoolean());
    }
}
