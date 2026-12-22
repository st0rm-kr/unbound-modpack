package dev.modmind.pocketbosses.client;

import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

/** Mesh coordinates are in blocks, relative to the eye position frozen at wind-up. */
class VfxMesh {
    static final String RADIANCE = "textures/vfx/voxel_glow.png";
    record Halo(Vec3 p, double radius, int rgb) {}
    final java.util.List<Halo> halos = new java.util.ArrayList<>();

    // RenderType.eyes uses ONE + ONE blending. Attenuate RGB, not just the alpha channel.
    void halo(Vec3 p, double radius, int color, double strength) {
        if (radius>.05 && strength*opacity>.01)
            halos.add(new Halo(p,radius,mix(0,color,strength*opacity)));
    }

    static final String ATLAS = "textures/vfx/skill_atlas.png";

    // Row-major 128 px cells. Keep the rim texels inside their own cell even on tilted quads.
    enum Tile {
        VOXEL, RUNES, STAR, SUN,
        SHOCK, CRATER, VORTEX, FLOWER,
        RETICLE, SHIELD, GLYPH, AURORA,
        BEAM, SLASH, LIGHTNING, ICE;

        final float u = (ordinal()%4 * 128 + .5f)/512;
        final float v = (ordinal()/4 * 128 + .5f)/512;
        static final float SIZE = 127f/512;
    }

    @FunctionalInterface
    interface Surface {
        void quad(Tile tile, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, double alpha);
    }

    static final Vec3 X = new Vec3(1,0,0), Y = new Vec3(0,1,0), Z = new Vec3(0,0,1);
    static final double TAU = 2*PI;
    private final Surface output;
    private final double opacity;

    VfxMesh(Surface output, double opacity) {
        this.output = output;
        this.opacity = opacity;
    }

    static Vec3 radial(double a) { return new Vec3(cos(a),0,sin(a)); }
    static Vec3 orbit(Vec3 x, Vec3 y, double a) { return x.scale(cos(a)).add(y.scale(sin(a))); }
    static Vec3 perpendicular(Vec3 dir) {
        return dir.cross(abs(dir.y)>.96 ? X : Y).normalize();
    }
    static int mix(int a, int b, double f) {
        f = Math.clamp(f,0,1);
        return (int)((a>>16)*(1-f)+(b>>16)*f)<<16 |
            (int)((a>>8&255)*(1-f)+(b>>8&255)*f)<<8 |
            (int)((a&255)*(1-f)+(b&255)*f);
    }

    void quad(Tile tile, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, double alpha) {
        double value = min(1,alpha*opacity);
        if (value>=1./255) output.quad(tile,a,b,c,d,color,value);
    }

    // u and v are half extents, with v pointing from the top of the texture to the bottom.
    void plane(Tile tile, Vec3 p, Vec3 u, Vec3 v, int color, double alpha) {
        quad(tile,p.subtract(u).subtract(v),p.add(u).subtract(v),p.add(u).add(v),p.subtract(u).add(v),color,alpha);
    }

    void disk(Tile tile, Vec3 center, double radius, double turn, int color, double alpha) {
        halo(center,radius*1.23,color,alpha*.34);
        plane(tile,center,radial(turn).scale(radius),radial(turn-PI/2).scale(radius),color,alpha);
    }

    void block(Vec3 p, double x, double y, double z, int color, double alpha) {
        box(Tile.VOXEL,p,X.scale(x*.5),Y.scale(y*.5),Z.scale(z*.5),color,alpha);
    }

    void cube(Vec3 p, double size, int color, double alpha) {
        block(p,size,size,size,color,alpha);
    }

    /** Oriented cuboid with independently shaded facets. All three axes are half extents. */
    void box(Tile tile, Vec3 p, Vec3 x, Vec3 y, Vec3 z, int color, double alpha) {
        int side = mix(color,0,.16), base = mix(color,0,.33);
        plane(tile,p.add(y),x,z.reverse(),color,alpha);
        plane(tile,p.subtract(y),x,z,base,alpha);
        plane(tile,p.add(z),x,y,color,alpha);
        plane(tile,p.subtract(z),x.reverse(),y,side,alpha);
        plane(tile,p.add(x),z.reverse(),y,side,alpha);
        plane(tile,p.subtract(x),z,y,base,alpha);
    }

    void bar(Vec3 a, Vec3 b, double width, int color, double alpha) {
        Vec3 dz = b.subtract(a);
        if (dz.lengthSqr()<1e-7 || width<.001) return;
        Vec3 x = perpendicular(dz.normalize());
        box(Tile.VOXEL,a.lerp(b,.5),x.scale(width*.5),dz.normalize().cross(x).scale(width*.5),dz.scale(.5),color,alpha);
    }

    /** Tapered square prism, shared by crystal facets, sweeping blades and plasma shells. */
    void taper(Vec3 a, Vec3 b, Vec3 u, Vec3 v, double r, double tip, int color, double alpha) {
        Vec3 x = u.scale(r), y = v.scale(r), s = u.scale(tip), t = v.scale(tip);
        Vec3 a0=a.subtract(x).subtract(y), a1=a.add(x).subtract(y), a2=a.add(x).add(y), a3=a.subtract(x).add(y);
        Vec3 b0=b.subtract(s).subtract(t), b1=b.add(s).subtract(t), b2=b.add(s).add(t), b3=b.subtract(s).add(t);
        quad(Tile.VOXEL,a0,a1,b1,b0,mix(color,0,.24),alpha);
        quad(Tile.VOXEL,a1,a2,b2,b1,color,alpha);
        quad(Tile.VOXEL,a2,a3,b3,b2,mix(color,0xffffff,.22),alpha);
        quad(Tile.VOXEL,a3,a0,b0,b3,mix(color,0,.11),alpha);
        quad(Tile.VOXEL,a3,a2,a1,a0,color,alpha);
        quad(Tile.VOXEL,b0,b1,b2,b3,color,alpha);
    }

    void crystal(Vec3 a, Vec3 b, double r, int dark, int light, double alpha) {
        Vec3 dir=b.subtract(a).normalize(), u=perpendicular(dir), v=dir.cross(u);
        Vec3 waist=a.lerp(b,.34);
        taper(a,waist,u,v,r*.18,r,dark,alpha);
        taper(waist,b,u,v,r,.008,light,alpha);
        bar(waist.add(u.scale(r)),b,r*.12,0xffffff,alpha);
    }

    void ring(Vec3 p, Vec3 u, Vec3 v, double r, double width, double spin, int count, int color, double alpha) {
        if (r<.03) return;
        for (int i=0;i<8;i++) halo(p.add(orbit(u,v,spin+i*PI/4).scale(r)),min(.87,r*.66),color,alpha*.24);
        for (int i=0;i<count;i++) {
            double a=spin+TAU*i/count;
            Vec3 dir=orbit(u,v,a), tangent=orbit(u,v,a+PI/2);
            double w=width*(i%4==0?1.35:1);
            box(Tile.VOXEL,p.add(dir.scale(r)),dir.scale(w*.5),tangent.scale(r*tan(PI/count)*1.02),
                u.cross(v).scale(w*.45),i%4==0?mix(color,0xffffff,.43):color,alpha);
        }
    }

    void strip(Tile tile, Vec3 a, Vec3 b, Vec3 widthA, Vec3 widthB, int color, double alpha) {
        quad(tile,a.subtract(widthA),b.subtract(widthB),b.add(widthB),a.add(widthA),color,alpha);
    }

    void bolt(Vec3 start, Vec3 end, double seed, int glow, double alpha) {
        Vec3 dir=end.subtract(start).normalize(), x=perpendicular(dir), y=dir.cross(x);
        Vec3 last=start;
        for (int i=1;i<=9;i++) {
            Vec3 p=start.lerp(end,i/9.);
            if (i!=9) p=p.add(x.scale(.26*sin(4*i+seed))).add(y.scale(.23*cos(2.5*i-seed)));
            bar(last,p,.051,0xf4ffff,alpha);
            bar(last,p,.12,glow,alpha*.36);
            last=p;
        }
        strip(Tile.LIGHTNING,start,end,x.scale(.68),x.scale(.68),glow,alpha*.64);
    }
}
