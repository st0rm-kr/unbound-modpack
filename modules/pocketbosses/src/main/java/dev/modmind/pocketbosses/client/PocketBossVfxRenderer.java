package dev.modmind.pocketbosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.modmind.pocketbosses.ModMindEntry;
import dev.modmind.pocketbosses.PocketBossVfxEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import static dev.modmind.pocketbosses.client.VfxMesh.Tile;

public final class PocketBossVfxRenderer extends EntityRenderer<PocketBossVfxEntity> {
    private static final ResourceLocation GLOW = ModMindEntry.id(VfxMesh.RADIANCE);
    private static final ResourceLocation ATLAS = ModMindEntry.id(VfxMesh.ATLAS);

    public PocketBossVfxRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public ResourceLocation getTextureLocation(PocketBossVfxEntity entity) { return ATLAS; }

    @Override public void render(PocketBossVfxEntity entity, float yaw, float partial, PoseStack stack,
                                 MultiBufferSource buffers, int light) {
        double age = entity.tickCount+partial;
        if (age>=entity.duration()) return;
        var pose = stack.last();
        var vertices = buffers.getBuffer(RenderType.entityTranslucentEmissive(ATLAS,false));
        boolean nearEye = entityRenderDispatcher.camera.getPosition().distanceToSqr(entity.position())<.75;
        var frame = new UltimateVfx(entity.style(),entity.localPath(),entity.castHeight(),entity.groundDrop(),
            age,nearEye,(tile,a,b,c,d,rgb,opacity) -> {
                int argb = (int)Math.round(opacity*255)<<24 | rgb;
                Vec3 normal = b.subtract(a).cross(d.subtract(a)).normalize();
                vertex(pose,vertices,a,tile.u,tile.v,argb,normal);
                vertex(pose,vertices,b,tile.u+Tile.SIZE,tile.v,argb,normal);
                vertex(pose,vertices,c,tile.u+Tile.SIZE,tile.v+Tile.SIZE,argb,normal);
                vertex(pose,vertices,d,tile.u,tile.v+Tile.SIZE,argb,normal);
            });
        frame.draw();

        // A single additional additive batch, after the translucent faces have been submitted.
        if (frame.halos.isEmpty()) return;
        var additive = buffers.getBuffer(RenderType.eyes(GLOW));
        var camera = entityRenderDispatcher.camera.getPosition().subtract(entity.position());
        for (var halo:frame.halos) {
            var p=halo.p();
            var view=camera.subtract(p);
            if (view.lengthSqr()<halo.radius()*halo.radius()) continue;
            var n=view.normalize();
            var x=VfxMesh.perpendicular(n).scale(halo.radius());
            var y=n.cross(x);
            int rgb=0xff000000|halo.rgb();
            vertex(pose,additive,p.subtract(x).subtract(y),0,0,rgb,n);
            vertex(pose,additive,p.add(x).subtract(y),1,0,rgb,n);
            vertex(pose,additive,p.add(x).add(y),1,1,rgb,n);
            vertex(pose,additive,p.subtract(x).add(y),0,1,rgb,n);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 p, float u, float v, int argb, Vec3 n) {
        out.addVertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z).setColor(argb).setUv(u,v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
            .setNormal(pose,(float)n.x,(float)n.y,(float)n.z);
    }
}
