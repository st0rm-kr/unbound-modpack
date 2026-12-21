package dev.modmind.pocketbosses.client;

import com.mojang.blaze3d.vertex.*;
import dev.modmind.pocketbosses.Signature;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

/** CPU inspection of the exact quad stream and UV coordinates used by the entity renderer. */
class ModelGalleryTest {
    @Test void drawContactSheets() throws IOException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (int view=0;view<3;view++) {
            var sheet=new BufferedImage(1200,8*242,BufferedImage.TYPE_INT_RGB);
            var g=sheet.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,15));
            for (var type:Signature.values()) {
                int x=type.ordinal()%4*300,y=type.ordinal()/4*242;
                g.setPaint(new GradientPaint(x,y,new Color(0x131928),x,y+239,new Color(0x334057)));
                g.fillRect(x,y,298,240);
                g.setColor(new Color(0x181f32));
                g.fillOval(x+81,y+181,138,19);
                String label=type.key().replace('_',' ');
                g.setColor(new Color(0xe4ecff));
                g.drawString(label,x+149-g.getFontMetrics().stringWidth(label)/2,y+224);
                var rig=new ChibiRig(type);
                var stream=new Raster(type,sheet,x+149,y+108,view);
                rig.root.part.render(new PoseStack(),stream,0,0);
                assertTrue(stream.pixels>1000,type.key());
                assertEquals(0,stream.index);
            }
            g.dispose();
            var path=new File("build/reports/pocketbosses/"+new String[]{"quarter","front","side"}[view]+".png");
            path.getParentFile().mkdirs();
            ImageIO.write(sheet,"png",path);
        }
    }
    private static class Raster implements VertexConsumer {
        record V(double x,double y,double z,double u,double v) {}
        final V[] verts=new V[4];
        int index,pixels;
        final BufferedImage img,base,glow;
        final int cx,cy;
        final double[] depth=new double[300*210];
        final double co,si,tilt;
        Raster(Signature s,BufferedImage out,int x,int y,int view) throws IOException {
            cx=x; cy=y;
            img=out;
            String path="/assets/pocketbosses/textures/entity/boss/"+s.key();
            base=ImageIO.read(getClass().getResourceAsStream(path+".png"));
            glow=ImageIO.read(getClass().getResourceAsStream(path+"_emissive.png"));
            Arrays.fill(depth,Double.MAX_VALUE);
            double angle=new double[]{.52,0,1.57}[view];
            co=Math.cos(angle);
            si=Math.sin(angle);
            tilt=view==0?.22:0;
        }
        @Override public void addVertex(float x,float y,float z,int color,float u,float v,int overlay,int light,float nx,float ny,float nz) {
            double xx=16*x,yy=16*y-15,zz=16*z;
            double dist=zz*co-xx*si;
            verts[index++]=new V((xx*co+zz*si)*9,(yy*Math.cos(tilt)-dist*Math.sin(tilt))*9,
                dist*Math.cos(tilt)+yy*Math.sin(tilt),u*64,v*64);
            if (index==4) {
                index=0;
                double lightness=.68+.36*Math.max(0,-.63*ny-.68*nz-.3*nx);
                triangle(verts[0],verts[1],verts[2],lightness);
                triangle(verts[0],verts[2],verts[3],lightness);
            }
        }
        void triangle(V a,V b,V c,double shade) {
            double det=(b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x);
            if (Math.abs(det)<.001) return;
            int left=(int)Math.floor(Math.min(a.x,Math.min(b.x,c.x))),right=(int)Math.ceil(Math.max(a.x,Math.max(b.x,c.x)));
            int top=(int)Math.floor(Math.min(a.y,Math.min(b.y,c.y))),bottom=(int)Math.ceil(Math.max(a.y,Math.max(b.y,c.y)));
            for (int y=top;y<=bottom;y++) for (int x=left;x<=right;x++) {
                double m=((x-a.x)*(c.y-a.y)-(y-a.y)*(c.x-a.x))/det;
                double n=((b.x-a.x)*(y-a.y)-(b.y-a.y)*(x-a.x))/det;
                double l=1-m-n;
                if (m<0 || n<0 || l<0 || x< -149 || x>148 || y< -105 || y>=105) continue;
                int pos=(y+105)*300+x+149;
                double z=a.z*l+b.z*m+c.z*n;
                if(z>=depth[pos]) continue;
                depth[pos]=z;
                int u=Math.clamp((int)(a.u*l+b.u*m+c.u*n),0,63),v=Math.clamp((int)(a.v*l+b.v*m+c.v*n),0,63);
                int rgb=base.getRGB(u,v);
                double brightness=glow.getRGB(u,v)>>>24>0?1.2:shade;
                int pixel=0;
                for(int shift=0;shift<24;shift+=8) pixel|=Math.min(255,(int)(((rgb>>shift)&255)*brightness))<<shift;
                img.setRGB(cx+x,cy+y,pixel);
                pixels++;
            }
        }
        public VertexConsumer addVertex(float x,float y,float z) { throw new UnsupportedOperationException(); }
        public VertexConsumer setColor(int r,int g,int b,int a) { return this; }
        public VertexConsumer setUv(float u,float v) { return this; }
        public VertexConsumer setUv1(int u,int v) { return this; }
        public VertexConsumer setUv2(int u,int v) { return this; }
        public VertexConsumer setNormal(float x,float y,float z) { return this; }
    }
}
