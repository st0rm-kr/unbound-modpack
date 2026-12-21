package dev.modmind.pocketbosses.client;

import java.util.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;
import dev.modmind.pocketbosses.*;

final class ChibiModel extends EntityModel<PocketBossEntity> {
    private final Map<Signature,ChibiRig> rigs=new EnumMap<>(Signature.class);
    private ChibiRig current;
    private boolean locked;
    @Override public void setupAnim(PocketBossEntity pet,float stride,float speed,float age,float yaw,float pitch) {
        var rig=rigs.computeIfAbsent(pet.style(),ChibiRig::new);
        current=rig;
        locked=PocketBossRenderer.silhouette;
        boolean sit=pet.isInSittingPose();
        float wave=Mth.sin(age*.13f), step=Mth.sin(stride*.85f)*(sit?0:speed);
        float cast=Mth.sin((pet.castAnimationTicks/23f)*Mth.PI);
        float strike=Mth.sin((pet.strikeTicks/9f)*Mth.PI);
        float lift=rig.type.hover?(sit?.15f:2.3f)+wave*(sit?.18f:.61f):wave*.12f+Math.abs(step)*.7f;
        rig.root.part.y=16-lift+(sit&&!rig.type.hover?2.31f:0)-cast*1.63f;
        rig.root.part.xRot=-cast*.24f+strike*.32f;
        rig.root.part.zRot=step*.072f+strike*.13f;
        rig.head.part.xRot=pitch*.012f+wave*.036f+(sit?.1f:0)-strike*.22f;
        rig.head.part.yRot=yaw*.012f;
        rig.head.part.zRot=sit?.11f+wave*.05f:wave*.025f;
        int i=0;
        for(var leg:rig.legs) {
            leg.part.xRot=sit?-1.23f:step*(i==0||i==3?.87f:-.87f);
            leg.part.zRot=sit?(i%2==0?.18f:-.18f):0;
            i++;
        }
        i=0;
        for(var arm:rig.arms) {
            int side=i++%2==0?-1:1;
            arm.part.xRot=step*side*.61f-strike*1.35f-cast*1.62f-(sit?.56f:0);
            arm.part.zRot=-side*(.16f+wave*.057f+cast*.54f+(rig.type==Signature.WARDEN?.84f:0));
        }
        for(var wing:rig.wings) {
            float side=Math.signum(wing.x);
            wing.part.zRot=side*(sit?.78f:.2f+Mth.sin(age*.49f)*.41f-cast*.52f);
            wing.part.yRot=side*(sit?-1.17f:-.29f);
        }
        i=0;
        for(var tail:rig.tails) {
            float sway=Mth.sin(age*.19f-i*.56f)*(sit?.24f:1);
            tail.part.xRot=sway*.13f-cast*.3f;
            tail.part.zRot=sway*.19f;
            tail.part.x=tail.x+sway*.38f;
            tail.part.y=tail.y+Mth.cos(age*.19f-i++*.56f)*.26f;
        }
        for(var orb:rig.orbit) {
            float angle=age*.05f+cast*.7f;
            orb.part.x=orb.x*Mth.cos(angle);
            orb.part.z=orb.x*Mth.sin(angle);
            orb.part.y=orb.y+wave*.6f;
            orb.part.yRot=-angle;
        }
    }
    @Override public void renderToBuffer(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color) {
        current.root.part.render(pose,vertices,light,overlay,locked?0xff101322:color);
    }
}
