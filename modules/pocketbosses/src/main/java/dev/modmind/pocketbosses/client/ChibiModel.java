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
        if (!pet.isAwake()) {
            recoveryPose(rig,pet.reviveProgress(age-pet.tickCount),age);
            return;
        }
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
    static void recoveryPose(ChibiRig rig,float progress,float age) {
        // Measure the fixed resting pose just once per rig, even when first seen mid-revival.
        if (Float.isNaN(rig.restingY)) {
            relax(rig,0,0,0);
            rig.root.part.y=0;
            rig.restingY=24-lowestPoint(rig);
        }
        float wake=Revival.smooth((progress-.12f)/.78f);
        relax(rig,wake,age,progress);
        float hover=rig.type.hover ? 2.3f+.61f*Mth.sin(age*.13f) : 0;
        rig.root.part.y=Mth.lerp(wake,rig.restingY,16-hover);
    }

    // Model pixels point down. Project each transformed cube's lowest corner, including
    // tilted ornaments, so a hovering boss rests on exactly the same plane as a walker.
    static float lowestPoint(ChibiRig rig) {
        float[] max={Float.NEGATIVE_INFINITY};
        rig.root.part.visit(new PoseStack(),(pose,path,index,cube) -> {
            var m=pose.pose();
            float y=16*m.m31() + m.m01()*(m.m01()>0?cube.maxX:cube.minX)
                +m.m11()*(m.m11()>0?cube.maxY:cube.minY)
                +m.m21()*(m.m21()>0?cube.maxZ:cube.minZ);
            max[0]=Math.max(max[0],y);
        });
        return max[0];
    }

    private static void relax(ChibiRig rig,float wake,float age,float progress) {
        float limp=1-wake;
        // Long tails and folded wings lie along the surface instead of propping the body up.
        boolean side=switch(rig.type) {
            case ENDER_DRAGON,INFERNAL_DRAGON,ELDER_GUARDIAN,ANCIENT_REMNANT,
                 THE_LEVIATHAN,SCYLLA,SANDWORM,NAGA,KRAKEN -> true;
            default -> false;
        };
        rig.root.part.xRot=side?0:-Mth.HALF_PI*limp;
        rig.root.part.zRot=side?(rig.type==Signature.SCYLLA?1:-1)*Mth.HALF_PI*limp:0;
        rig.head.part.xRot=-.075f*limp;
        rig.head.part.yRot=.16f*limp;
        rig.head.part.zRot=.17f*limp;
        for (var leg:rig.legs) {
            leg.part.xRot=-.28f*limp;
            leg.part.zRot=-Math.signum(leg.x)*.21f*limp;
        }
        for (var arm:rig.arms) {
            arm.part.xRot=-.16f*limp;
            arm.part.zRot=-Math.signum(arm.x)*Mth.lerp(wake,.36f,rig.type==Signature.WARDEN?1:.16f);
        }
        for (var wing:rig.wings) {
            float sign=Math.signum(wing.x);
            wing.part.zRot=sign*Mth.lerp(wake,.12f,.2f+Mth.sin(age*.49f)*.41f);
            wing.part.yRot=sign*Mth.lerp(wake,-1.52f,-.29f);
        }
        for (var tail:rig.tails) {
            tail.part.x=tail.x;
            tail.part.y=tail.y;
            tail.part.xRot=tail.part.zRot=0;
        }
        for (var orb:rig.orbit) {
            float elapsed=progress*PocketBossEntity.REVIVE_DURATION;
            float start=Mth.wrapDegrees((age-elapsed)*.05f*Mth.RAD_TO_DEG)*Mth.DEG_TO_RAD;
            float angle=wake==0 ? 0 : wake*(start+elapsed*.05f);
            orb.part.x=orb.x*Mth.cos(angle);
            orb.part.y=orb.y+wake*Mth.sin(age*.13f)*.6f;
            orb.part.z=orb.x*Mth.sin(angle);
            orb.part.yRot=-angle;
        }
    }

    @Override public void renderToBuffer(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color) {
        current.root.part.render(pose,vertices,light,overlay,locked?0xff101322:color);
    }
}
