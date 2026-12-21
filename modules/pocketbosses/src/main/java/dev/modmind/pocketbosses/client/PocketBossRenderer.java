package dev.modmind.pocketbosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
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
                var glow=ModMindEntry.id("textures/entity/boss/"+pet.style().key()+"_emissive.png");
                getParentModel().renderToBuffer(pose,buffers.getBuffer(RenderType.eyes(glow)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
            }
        });
    }
    @Override public ResourceLocation getTextureLocation(PocketBossEntity pet) {
        return ModMindEntry.id("textures/entity/boss/"+pet.style().key()+".png");
    }
    @Override protected void scale(PocketBossEntity pet,PoseStack pose,float delta) { pose.scale(.8f,.8f,.8f); }
}
