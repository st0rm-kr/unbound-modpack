package dev.modmind.pocketbosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import dev.modmind.pocketbosses.RevivalAltarBlockEntity;

public final class RevivalAltarRenderer implements BlockEntityRenderer<RevivalAltarBlockEntity> {
    public RevivalAltarRenderer(BlockEntityRendererProvider.Context ctx) {}
    @Override public void render(RevivalAltarBlockEntity altar,float delta,PoseStack pose,MultiBufferSource buffer,int light,int overlay) {
        if (altar.core().isEmpty()) return;
        long time=altar.getLevel().getGameTime();
        float t=altar.remaining()>0?(100-altar.remaining()+delta)/100f:0;
        pose.pushPose();
        pose.translate(.5,1.33+.073*Math.sin(((time%3600)+delta)*.16)+t*1.15,.5);
        pose.mulPose(Axis.YP.rotationDegrees((time%360+delta)*2+1350*t*t));
        float phase=t*Mth.TWO_PI;
        pose.mulPose(Axis.XP.rotationDegrees(15f*Mth.sin(phase*2)));
        float scale=.69f+.065f*Mth.sin(phase*3);
        pose.scale(scale,scale,scale);
        var renderer=Minecraft.getInstance().getItemRenderer();
        renderer.renderStatic(altar.core(),ItemDisplayContext.FIXED,LightTexture.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY,pose,buffer,altar.getLevel(),0);
        if (altar.remaining()>0) {
            pose.mulPose(Axis.YP.rotationDegrees(90f));
            renderer.renderStatic(altar.core(),ItemDisplayContext.FIXED,LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,pose,buffer,altar.getLevel(),0);
        }
        pose.popPose();
        if (t>0) BeaconRenderer.renderBeaconBeam(pose,buffer,ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png"),
            delta,1,time,1,3,0xff000000|altar.color(),.055f+t*.073f,.24f+t*.15f);
    }
}
