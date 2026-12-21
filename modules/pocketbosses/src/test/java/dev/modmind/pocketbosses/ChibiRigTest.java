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
