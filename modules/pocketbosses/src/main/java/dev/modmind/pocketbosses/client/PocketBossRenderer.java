package dev.modmind.pocketbosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import dev.modmind.pocketbosses.*;

public final class PocketBossRenderer extends MobRenderer<PocketBossEntity,ChibiModel> {
    static boolean silhouette;
    public PocketBossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx,new ChibiModel(),.32f);
        addLayer(new RenderLayer<PocketBossEntity,ChibiModel>(this) {
            @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,PocketBossEntity pet,
                    float stride,float speed,float delta,float age,float yaw,float pitch) {
                if (silhouette || pet.isInvisible() || !Config.GLOW.get()) return;
                if (pet.state()==PocketBossEntity.DOWNED ||
                        (pet.state()==PocketBossEntity.REVIVING && pet.reviveProgress(delta)<=.45f)) return;
                var glow=ModMindEntry.id("textures/entity/boss/"+pet.style().key()+"_emissive.png");
                getParentModel().renderToBuffer(pose,buffers.getBuffer(RenderType.eyes(glow)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
            }
        });
    }
    @Override public void render(PocketBossEntity pet,float yaw,float delta,PoseStack pose,MultiBufferSource buffers,int light) {
        if (pet.state()==PocketBossEntity.REVIVING && !silhouette && !pet.isInvisible()) {
            float t=pet.reviveProgress(delta);
            float envelope=Revival.smooth(t/.16f)*Revival.smooth((1-t)/.14f);
            float width=(.54f+.46f*t)*envelope;
            if (width>.005f) {
                pose.pushPose();
                // Vanilla centers its beam on a block. Keep it at the feet, outside the pet's spin.
                pose.translate(-.5,0,-.5);
                int gold=((int)(255*envelope)<<24) | 0xFFDC52;
                BeaconRenderer.renderBeaconBeam(pose,buffers,BeaconRenderer.BEAM_LOCATION,delta,1,
                    pet.level().getGameTime(),0,Revival.BEAM_HEIGHT,gold,.12f*width,.53f*width);
                pose.popPose();
            }
        }
        super.render(pet,yaw,delta,pose,buffers,light);
    }

    @Override protected void setupRotations(PocketBossEntity pet,PoseStack pose,float age,float yaw,float delta,float scale) {
        if (pet.isAwake()) {
            if (pet.landingTicks>0)
                pose.translate(0,Revival.HEIGHT*Revival.smooth((pet.landingTicks-delta)/Revival.LANDING_TICKS),0);
            super.setupRotations(pet,pose,age,yaw,delta,scale);
            return;
        }
        float t=pet.reviveProgress(delta);
        pose.translate(0,Revival.lift(t),0);
        pose.mulPose(Axis.YP.rotationDegrees(180-yaw+360*Revival.smooth(t)));
    }

    @Override public ResourceLocation getTextureLocation(PocketBossEntity pet) {
        return ModMindEntry.id("textures/entity/boss/"+pet.style().key()+".png");
    }
    @Override protected void scale(PocketBossEntity pet,PoseStack pose,float delta) { pose.scale(.8f,.8f,.8f); }
}
