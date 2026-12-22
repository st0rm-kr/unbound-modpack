package dev.modmind.pocketbosses.client;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import dev.modmind.pocketbosses.Signature;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.*;

class ChibiRigTest {
    @Test void collapsedRigsStayStillOnTheGroundAndReturnUpright() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (var s:Signature.values()) {
            var rig=new ChibiRig(s);
            ChibiModel.recoveryPose(rig,.6f,45); // Start tracking an already reviving pet.
            ChibiModel.recoveryPose(rig,0,12);
            var root=rig.root.part;
            assertEquals(Math.PI/2,Math.abs(root.xRot)+Math.abs(root.zRot),1e-5,s.key());
            var rest=root.getAllParts().map(p -> List.of(p.x,p.y,p.z,p.xRot,p.yRot,p.zRot)).toList();
            ChibiModel.recoveryPose(rig,0,139);
            assertEquals(rest,root.getAllParts().map(p -> List.of(p.x,p.y,p.z,p.xRot,p.yRot,p.zRot)).toList(),s.key());
            float[] bottom={Float.NEGATIVE_INFINITY};
            root.visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,i,cube) -> {
                for (float x:new float[]{cube.minX,cube.maxX})
                    for (float y:new float[]{cube.minY,cube.maxY})
                        for (float z:new float[]{cube.minZ,cube.maxZ}) {
                            var point=new org.joml.Vector3f(x,y,z).div(16).mulPosition(pose.pose());
                            bottom[0]=Math.max(bottom[0],point.y);
                        }
            });
            assertEquals(1.5f,bottom[0],1e-5,s.key());
            ChibiModel.recoveryPose(rig,1,180);
            assertEquals(0,root.xRot,1e-5,s.key());
            assertEquals(0,root.zRot,1e-5,s.key());
        }
    }
    @Test void everyRigHasArticulatedGeometryAndMatchedTextures() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (var s:Signature.values()) {
            var rig=new ChibiRig(s);
            int[] count={0};
            rig.root.part.visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube) -> count[0]++);
            assertTrue(count[0]>=16,s.key()+" cubes "+count[0]);
            assertTrue(rig.root.part.getAllParts().count()>=2);
            for (String suffix:List.of("", "_emissive")) {
                var path="/assets/pocketbosses/textures/entity/boss/"+s.key()+suffix+".png";
                try (var in=getClass().getResourceAsStream(path)) {
                    assertNotNull(in,path);
                    var image=ImageIO.read(in);
                    assertEquals(64,image.getWidth());
                    assertEquals(64,image.getHeight());
                    if (!suffix.isEmpty()) {
                        assertEquals(0,image.getRGB(63,31)>>>24);
                        assertEquals(255,image.getRGB(3,34)>>>24);
                    }
                }
            }
        }
    }
}
