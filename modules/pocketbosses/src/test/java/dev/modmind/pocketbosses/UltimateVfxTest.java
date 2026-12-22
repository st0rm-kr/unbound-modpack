package dev.modmind.pocketbosses.client;

import dev.modmind.pocketbosses.*;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.*;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import static java.lang.Math.*;
import static org.junit.jupiter.api.Assertions.*;

class UltimateVfxTest {
    private static BufferedImage atlas,radiance;

    @BeforeAll static void bootstrap() throws IOException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        try (var stream=UltimateVfxTest.class.getResourceAsStream("/assets/pocketbosses/"+VfxMesh.RADIANCE)) {
            assertNotNull(stream);
            radiance=ImageIO.read(stream);
        }
        try (var stream=UltimateVfxTest.class.getResourceAsStream("/assets/pocketbosses/"+VfxMesh.ATLAS)) {
            assertNotNull(stream);
            atlas=ImageIO.read(stream);
        }
    }

    @Test void allAtlasCellsAreAddressableAndPainted() {
        assertEquals(64,radiance.getWidth());
        assertEquals(64,radiance.getHeight());
        assertEquals(0,radiance.getRGB(0,0));
        assertTrue((radiance.getRGB(32,32)&255)>220);
        assertEquals(512,atlas.getWidth());
        assertEquals(512,atlas.getHeight());
        assertTrue(atlas.getColorModel().hasAlpha());
        for (var tile:VfxMesh.Tile.values()) {
            Set<Integer> colors=new HashSet<>();
            int painted=0;
            for (int j=0;j<128;j++) for (int i=0;i<128;i++) {
                int c=atlas.getRGB((int)(tile.u*512)+i,(int)(tile.v*512)+j);
                if ((c>>>24)>0) painted++;
                colors.add(c);
            }
            assertTrue(painted>200 && colors.size()>1,tile.name());
            if (tile!=VfxMesh.Tile.VOXEL && tile!=VfxMesh.Tile.ICE)
                assertTrue(painted<128*128,tile.name());
        }
    }

    @Test void everySignatureEmitsFiniteAnimatedVolume() {
        assertEquals(32,Signature.values().length);
        Set<Integer> fingerprints=new HashSet<>();
        Set<VfxMesh.Tile> used=EnumSet.noneOf(VfxMesh.Tile.class);
        for (Signature s:Signature.values()) {
            var profile=VfxProfile.of(s);
            assertTrue(profile.duration()>=24 && profile.duration()<=36);
            assertEquals(0,profile.opacity(0));
            assertEquals(1,profile.opacity(10));
            assertEquals(0,profile.opacity(profile.duration()));
            for (Vec3 aim:List.of(VfxMesh.Z,VfxMesh.Y,new Vec3(.52,-.4,.78).normalize())) {
                var path=SkillPath.of(Vec3.ZERO,aim.scale(20),aim);
                int last=0;
                for (double age:new double[]{1.5,7.25,11,16,profile.duration()-.75}) {
                    var quads=new ArrayList<Face>();
                    new UltimateVfx(s,path,1.62,1.62,age,aim==VfxMesh.Y,
                        (t,a,b,c,d,rgb,alpha)->quads.add(new Face(t,a,b,c,d,rgb,alpha))).draw();
                    assertTrue(quads.size()>12 && quads.size()<4096,s.key()+" "+quads.size());
                    double bottom=100, top=-100;
                    for (var q:quads) {
                        assertTrue(q.alpha>0 && q.alpha<=1);
                        used.add(q.tile);
                        for (Vec3 p:List.of(q.a,q.b,q.c,q.d)) {
                            assertTrue(p.lengthSqr()<40*40,s.key());
                            bottom=min(bottom,p.y);
                            top=max(top,p.y);
                        }
                    }
                    assertTrue(top-bottom>.05,s.key());
                    int hash=quads.hashCode();
                    assertNotEquals(last,hash,s.key());
                    last=hash;
                    if (age==7.25 && aim==VfxMesh.Z) assertTrue(fingerprints.add(hash),s.key());
                }
            }
        }
        assertEquals(32,fingerprints.size());
        assertEquals(EnumSet.allOf(VfxMesh.Tile.class),used);
    }

    private record Face(VfxMesh.Tile tile,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,double alpha) {
        double depth() { return a.add(b).add(c).add(d).dot(VIEW); }
    }

    // Offline orthographic contact sheet of the renderer's textured quads, without launching a client.
    private static final Vec3 VIEW=new Vec3(1,.60,.62).normalize();
    private static final Vec3 RIGHT=new Vec3(-.62,0,1).normalize();
    private static final Vec3 UP=RIGHT.cross(VIEW);
    private static final int W=400,H=246;

    @Test void renderContactSheet() throws IOException {
        var sheet=new BufferedImage(W*4,H*8,BufferedImage.TYPE_INT_RGB);
        var g=sheet.createGraphics();
        g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,15));
        for (var s:Signature.values()) {
            int x=s.ordinal()%4*W,y=s.ordinal()/4*H;
            g.setColor(new Color(0x121c2b));
            g.fillRect(x,y,W-2,H-2);
            var faces=new ArrayList<Face>();
            double distance=switch (s.pattern) {
                case ARC,RING -> 5;
                case CONE,WAVE -> 10;
                default -> 13;
            };
            double age=switch (s.pattern) {
                case VOLLEY -> 7;
                case METEOR,STORM -> 9.6;
                default -> 12.5;
            };
            var path=SkillPath.of(Vec3.ZERO,VfxMesh.Z.scale(distance),VfxMesh.Z);
            var frame=new UltimateVfx(s,path,1.62,1.62,age,false,
                (t,a,b,c,d,color,alpha)->faces.add(new Face(t,a,b,c,d,color,alpha)));
            frame.draw();
            faces.sort(Comparator.comparingDouble(Face::depth));
            var xs=new DoubleSummaryStatistics();
            var ys=new DoubleSummaryStatistics();
            for (var face:faces) for (var p:List.of(face.a,face.b,face.c,face.d)) {
                xs.accept(RIGHT.dot(p));
                ys.accept(UP.dot(p));
            }
            double scale=min((W-28)/(xs.getMax()-xs.getMin()),(H-46)/(ys.getMax()-ys.getMin()));
            int pixels=0;
            for (var face:faces) {
                var points=new ArrayList<Vec3>();
                for (var p:List.of(face.a,face.b,face.c,face.d)) points.add(new Vec3(
                    x+W*.5+(RIGHT.dot(p)-(xs.getMin()+xs.getMax())*.5)*scale,
                    y+H*.45-(UP.dot(p)-(ys.getMin()+ys.getMax())*.5)*scale,0));
                pixels+=triangle(sheet,face,points.get(0),points.get(1),points.get(3),false);
                pixels+=triangle(sheet,face,points.get(2),points.get(3),points.get(1),true);
            }
            assertTrue(frame.halos.size()<128);
            for (var light:frame.halos) {
                int cx=(int)(x+W*.5+(RIGHT.dot(light.p())-(xs.getMin()+xs.getMax())*.5)*scale);
                int cy=(int)(y+H*.45-(UP.dot(light.p())-(ys.getMin()+ys.getMax())*.5)*scale);
                int r=(int)ceil(light.radius()*scale);
                for (int j=max(y,cy-r);j<min(y+H-2,cy+r);j++) for (int i=max(x,cx-r);i<min(x+W-2,cx+r);i++) {
                    int u=(int)((i-cx+r)*32./r), v=(int)((j-cy+r)*32./r);
                    int strength=radiance.getRGB(u,v)&255, src=sheet.getRGB(i,j), rgb=0;
                    for (int shift=0;shift<24;shift+=8)
                        rgb|=min(255,(src>>shift&255)+strength*(light.rgb()>>shift&255)/255)<<shift;
                    sheet.setRGB(i,j,rgb);
                }
            }
            assertTrue(pixels>500,s.key());
            g.setColor(new Color(0xdceafe));
            String label=s.name().replace('_',' ');
            g.drawString(label,x+(W-g.getFontMetrics().stringWidth(label))/2,y+H-13);
        }
        g.dispose();
        File out=new File("build/reports/pocketbosses/ultimates.png");
        out.getParentFile().mkdirs();
        ImageIO.write(sheet,"png",out);
    }

    private static int triangle(BufferedImage sheet,Face face,Vec3 a,Vec3 b,Vec3 c,boolean flip) {
        int count=0;
        Vec3 ab=b.subtract(a),ac=c.subtract(a);
        double area=ab.x*ac.y-ac.x*ab.y;
        if (abs(area)<1e-6) return 0;
        for (int y=(int)min(a.y,min(b.y,c.y));y<=max(a.y,max(b.y,c.y));y++)
            for (int x=(int)min(a.x,min(b.x,c.x));x<=max(a.x,max(b.x,c.x));x++) {
                double u=((x-a.x)*ac.y-(y-a.y)*ac.x)/area;
                double v=((y-a.y)*ab.x-(x-a.x)*ab.y)/area;
                if (u<0 || v<0 || u+v>1) continue;
                int sample=atlas.getRGB((int)(512*face.tile.u+127*(flip?1-u:u)),(int)(512*face.tile.v+127*(flip?1-v:v)));
                if ((sample>>>24)==0) continue;
                int rgb=0;
                for (int i=0;i<24;i+=8) rgb|=((sample>>i&255)*(face.color>>i&255)/255)<<i;
                sheet.setRGB(x,y,VfxMesh.mix(sheet.getRGB(x,y)&0xffffff,rgb,face.alpha*(sample>>>24)/255));
                count++;
            }
        return count;
    }
}
