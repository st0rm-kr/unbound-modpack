package dev.modmind.pocketbosses.client;

import dev.modmind.pocketbosses.Signature;
import dev.modmind.pocketbosses.SkillPath;
import dev.modmind.pocketbosses.VfxProfile;
import net.minecraft.world.phys.Vec3;
import static dev.modmind.pocketbosses.Signature.*;
import static dev.modmind.pocketbosses.VfxProfile.ease;
import static java.lang.Math.*;

/** Stateless animation sampled at fractional ticks. All travel stops on the last damage tick. */
final class UltimateVfx extends VfxMesh {
    private final Signature style;
    private final SkillPath path;
    private final Vec3 end, side, up, aim, floor, targetFloor, forward;
    private final int core, glow, dark;
    private final double age, travel, spin, impact, rise, eyeAlpha;
    private final boolean nearEye;

    UltimateVfx(Signature style, SkillPath path, double eyeHeight, double drop, double age,
                boolean nearEye, Surface output) {
        super(output,VfxProfile.of(style).opacity(age));
        var colors=VfxProfile.of(style);
        this.style=style;
        this.path=path;
        this.age=age;
        this.nearEye=nearEye;
        core=colors.core();
        glow=colors.glow();
        dark=colors.shadow();
        end=path.end();
        side=path.side();
        aim=path.aim();
        up=side.cross(aim).normalize();
        forward=Y.cross(side).normalize();
        floor=Y.scale(.045-eyeHeight);
        targetFloor=end.add(0,.05-drop,0);
        travel=min(1,(age+1)/SkillPath.TRAVEL);
        spin=age*.13;
        impact=ease((age-10)/4);
        rise=ease(age/8);
        eyeAlpha=nearEye?.19:1;
    }

    void draw() {
        switch (style) {
            case ENDER_DRAGON, FROSTMAW, INFERNAL_DRAGON -> breath();
            case WITHER, NIGHT_LICH, TWILIGHT_LICH, HYDRA -> volley();
            case WARDEN, ELDER_GUARDIAN, THE_HARBINGER -> laser();
            case IGNIS, MALEDICTUS, FERROUS_WROUGHTNAUT -> cleave();
            case NETHERITE_MONSTROSITY -> volcano();
            case ENDER_GUARDIAN -> singularity();
            case THE_LEVIATHAN -> maelstrom();
            case ANCIENT_REMNANT -> sandWave();
            case SCYLLA -> tempest();
            case GAUNTLET, UR_GHAST, ALPHA_YETI -> meteor();
            case OBSIDILITH -> pillars();
            case VOID_BLOSSOM -> lotus();
            case UMVUTHI -> solar();
            case YETI -> glacier();
            case UNDERWORLD_KNIGHT -> soulFire();
            case SANDWORM -> jaws();
            case KRAKEN -> kraken();
            case NAGA -> serpents();
            case MINOSHROOM -> spores();
            case KNIGHT_PHANTOM -> armory();
            case SNOW_QUEEN -> aurora();
        }
    }

    private void sparks(Vec3 p, double radius, double height, int count, int color) {
        for (int i=0;i<count;i++) {
            double f=(i*.618+age*.047)%1;
            Vec3 q=p.add(radial(i*2.4+spin*.25).scale(radius*(.35+.65*f))).add(0,f*height,0);
            cube(q,(.06+.09*sin(f*PI))*(i%3==0?1.3:.72),i%3==0?core:color,sin(f*PI));
        }
    }

    private void burst(Vec3 p, double size, int color, double alpha) {
        for (int i=0;i<12;i++) {
            Vec3 d=orbit(side,up,TAU*i/12+spin*.25);
            double len=size*(i%3==0?1.18:i%2==0?.85:.59);
            crystal(p,p.add(d.scale(len)),size*.079,color,core,alpha);
        }
        halo(p,size*1.8,color,alpha*.78);
        cube(p,size*.28,0xffffff,alpha);
    }

    private void orb(Vec3 p, double r, int inside, int rim, double alpha) {
        for (int i=-3;i<=3;i++) {
            double w=r*sqrt(1-i*i*.085);
            box(Tile.VOXEL,p.add(0,i*r*.261,0),radial(spin*.6).scale(w*.86),Y.scale(.136*r),
                radial(spin*.6+PI/2).scale(w*.86),mix(inside,rim,.045*i*i),alpha);
        }
        box(Tile.VOXEL,p,radial(spin*.6).scale(r*.95),Y.scale(r*.55),
            radial(spin*.6+PI/2).scale(r*.95),rim,alpha*.25);
    }

    private void magma(Vec3 p, double r, double a) {
        Vec3 x=orbit(side,up,a), y=orbit(side,up,a+PI/2);
        box(Tile.VOXEL,p,x.scale(r),y.scale(r),aim.scale(r),core,1);
        for (int i=-1;i<=1;i+=2) for (int j=-1;j<=1;j+=2) for (int k=-1;k<=1;k+=2) {
            Vec3 q=p.add(x.scale(.59*i*r)).add(y.scale(.59*j*r)).add(aim.scale(.59*k*r));
            box(Tile.VOXEL,q,x.scale(.48*r),y.scale(.47*r),aim.scale(.48*r),i*j*k>0?dark:mix(glow,dark,.6),1);
        }
        box(Tile.VOXEL,p,x.scale(r*1.19),y.scale(r*1.19),aim.scale(r*1.19),glow,.27);
    }

    private void breath() {
        boolean ice=style==FROSTMAW, fire=style==INFERNAL_DRAGON;
        Vec3 head=path.point(travel);
        halo(head,4.28,glow,.54*eyeAlpha);
        double radius=3*travel;
        disk(fire?Tile.FLOWER:ice?Tile.SHOCK:Tile.RUNES,targetFloor,3.7,.4*spin,glow,.32+.66*travel);
        // Rotating faceted cone with sparse helixes wrapped around the continuous inner jet.
        for (int i=0;i<3;i++) {
            double a=spin+i*PI/3;
            Vec3 u=orbit(side,up,a), v=orbit(side,up,a+PI/2);
            double r=radius*(.18+.24*i);
            taper(path.origin(),head,u,v,.055,r,i==0?core:i==1?glow:dark,(.59-i*.19)*eyeAlpha);
            strip(Tile.BEAM,path.origin(),head,u.scale(.08),u.scale(radius),core,.63*eyeAlpha);
        }
        for (int i=0;i<6;i++) {
            Vec3 prev=path.origin();
            for (int j=1;j<=12;j++) {
                double t=j/12.*travel;
                Vec3 d=orbit(side,up,spin*1.4+i*TAU/6+t*4);
                Vec3 p=path.point(t).add(d.scale((1.4+.66*(i%3))*t));
                strip(Tile.SLASH,prev,p,d.scale(.27*t),d.scale(.34*t),i%2==0?glow:core,.83);
                if (j%3==0) cube(p,.055+.18*t,glow,.8);
                prev=p;
            }
        }
        for (int i=0;i<(ice?4:2);i++) {
            double t=(.3+.62*((i*.5+age*.028)%1))*travel;
            if (ice) t=(.29+.68*((i*.25+age*.032)%1))*travel;
            ring(path.point(t),side,up,t*2.6,.095+.09*t,spin+i,24,i%2==0?core:glow,.82);
        }
        for (int i=0;i<(fire?4:13);i++) {
            double t=travel*(fire?.54+i*.14:.36+.62*((i*.317+age*.037)%1));
            Vec3 d=orbit(side,up,i*2.4+spin);
            Vec3 p=path.point(t).add(d.scale(2.95*t));
            if (fire) {
                magma(p,.23+i*.047,spin+i);
                strip(Tile.BEAM,p.subtract(aim.scale(2)),p,d.scale(.08),d.scale(.68),glow,.9);
            } else {
                crystal(p,p.add(aim.scale(.36+.4*t)).add(d.scale(.4)),.12+.14*t,dark,core,.88);
                if (ice) box(Tile.ICE,p,side.scale(.21),up.scale(.21),aim.scale(.21),glow,.74);
            }
        }
        if (ice) box(Tile.ICE,head,side.scale(1.08),up.scale(1.08),aim.scale(1.08),glow,.57*eyeAlpha);
        sparks(targetFloor,3,2.2,16,glow);
    }

    private void skull(Vec3 p, double lane) {
        Vec3 z=aim.add(side.scale(lane*.24*cos(travel*PI))).normalize();
        Vec3 x=perpendicular(z), y=x.cross(z);
        box(Tile.VOXEL,p,x.scale(.52),y.scale(.46),z.scale(.48),glow,.36);
        box(Tile.VOXEL,p,x.scale(.46),y.scale(.4),z.scale(.42),0x222834,1);
        box(Tile.VOXEL,p.add(y.scale(-.32)),x.scale(.34),y.scale(.16),z.scale(.37),dark,1);
        for (int i:new int[]{-1,1}) {
            Vec3 eye=p.add(x.scale(i*.212)).add(z.scale(.432));
            box(Tile.VOXEL,eye,x.scale(.134),y.scale(.084),z.scale(.026),core,1);
            bar(p.add(x.scale(i*.47)).subtract(z.scale(.42)),p.add(x.scale(i*.47)).add(z.scale(.42)),.048,glow,1);
        }
        for (int i=-1;i<=1;i++) box(Tile.VOXEL,p.add(x.scale(i*.125)).add(z.scale(.39)).subtract(y.scale(.305)),
            x.scale(.044),y.scale(.053),z.scale(.025),glow,1);
    }

    private void volley() {
        boolean star=style==NIGHT_LICH, green=style==TWILIGHT_LICH, hydra=style==HYDRA;
        int lanes=star?5:3;
        if (green) {
            Vec3 p=path.point(min(.27,1.85/max(1,end.length())));
            plane(Tile.RUNES,p,orbit(side,up,spin*.42).scale(1.65),orbit(side,up,spin*.42+PI/2).scale(1.65),glow,.93);
            plane(Tile.STAR,p.add(aim.scale(.035)),orbit(side,up,-spin).scale(1.02),
                orbit(side,up,PI/2-spin).scale(1.02),core,.78);
        }
        if (star) disk(Tile.STAR,floor.add(end.x*.25,0,end.z*.25),3.6,spin*.31,glow,1);
        double tail=ease((age-11)/11);
        for (int i=0;i<lanes;i++) {
            double lane=i*2./(lanes-1)-1;
            Vec3 p=path.volley(travel,lane);
            Vec3 last=p;
            for (int j=1;j<=14;j++) {
                double t=travel*(1-j/15.*(1-tail));
                Vec3 q=path.volley(t,lane);
                double w=(1-j/16.)*(1-tail);
                strip(Tile.BEAM,last,q,up.scale(w*.52),up.scale(w*.48),glow,.92*w);
                strip(Tile.SLASH,last,q,side.scale(w*.28),side.scale(w*.25),core,.8*w);
                if (!star && !green) cube(q.add(0,.18*sin(j+spin),0),.26*w,hydra?glow:dark,.84*w);
                if (j%2==0) cube(q.add(side.scale(.26*sin(j*7+age))),.11*w,core,w);
                last=q;
            }
            if (travel>=1 && i!=lanes/2) continue;
            halo(p,1.33,glow,.56);
            if (star) {
                crystal(p.subtract(aim.scale(.54)),p.add(aim.scale(.66)),.31,dark,core,1);
                burst(p,.62,glow,.92);
            } else if (green) orb(p,.4,core,glow,.87);
            else if (hydra) magma(p,.38,spin*.9+i);
            else skull(p,lane);
        }
        disk(hydra?Tile.FLOWER:Tile.SHOCK,targetFloor,1.1+2*impact,spin*.25,glow,.16+.84*impact);
        if (impact>0) {
            burst(end,1.64,glow,impact);
            sparks(targetFloor,2.2,2,18,glow);
        }
    }

    private void laser() {
        boolean aqua=style==ELDER_GUARDIAN, red=style==THE_HARBINGER;
        int count=red?3:aqua?4:7;
        double r=aqua?.26:red?.145:.12;
        for (int i=0;i<8;i++) {
            Vec3 a=path.point(i/8.), b=path.point((i+1)/8.);
            int tint=aqua?mix(dark,glow,i/7.):glow;
            Vec3 x=orbit(side,up,spin), y=orbit(side,up,spin+PI/2);
            halo(a.lerp(b,.5),1.46,tint,.58*eyeAlpha);
            taper(a,b,x,y,r,r,aqua?mix(0xffcc65,0xcfffff,i/7.):core,.94*eyeAlpha);
            taper(a,b,x,y,r*1.85,r*1.85,tint,.36*eyeAlpha);
            strip(Tile.BEAM,a,b,x.scale(4*r),x.scale(4*r),tint,.63*eyeAlpha);
            strip(Tile.BEAM,a,b,y.scale(4*r),y.scale(4*r),tint,.63*eyeAlpha);
        }
        for (int i=0;i<count;i++) {
            double t=red||aqua?(i+1.)/(count+1):(.03+.95*((i+age*.28)%count)/count);
            Vec3 p=path.point(t);
            double a=spin+i*1.7;
            if (red) {
                plane(Tile.RETICLE,p,orbit(side,up,a*.46).scale(1.63),orbit(side,up,a*.46+PI/2).scale(1.63),glow,1);
                Vec3 d=orbit(side,up,a);
                bolt(path.point(t-.21).add(d.scale(.49)),path.point(t+.21).add(d.scale(.83)),i+floor(age/2),glow,.9);
            } else if (aqua) {
                ring(p,side,up,1.08,.16,a,20,glow,.92);
                for (int j=0;j<4;j++) {
                    Vec3 d=orbit(side,up,a+j*PI/2);
                    crystal(p.add(d.scale(.78)),p.add(d.scale(1.48)),.17,0x2cb895,core,1);
                }
            } else {
                double size=.37+1.66*t;
                ring(p,side,up,size,.102,a,24,glow,.94);
                ring(p,side,up,size*1.32,.066,-a,16,dark,.64);
            }
        }
        if (aqua) ring(end,side,up,1.49,.124,spin,28,core,1);
        burst(end,aqua?1.82:.89,glow,1);
    }

    private void weapon(Vec3 p, Vec3 dir, Vec3 wide, double scale, boolean axe) {
        Vec3 x=wide.scale(scale), y=dir.scale(scale), z=dir.cross(wide).normalize().scale(scale);
        bar(p.subtract(y.scale(.86)),p.add(y.scale(.48)),scale*.12,dark,.98);
        box(Tile.VOXEL,p.subtract(y.scale(.33)),x.scale(.34),y.scale(.07),z.scale(.075),glow,.97);
        if (axe) {
            for (int i=-1;i<=1;i+=2) for (int j=0;j<4;j++) {
                Vec3 q=p.add(x.scale(i*(.112+j*.112))).add(y.scale(.39));
                box(Tile.VOXEL,q,x.scale(.061),y.scale(.19+.056*j),z.scale(.09),j==3?core:glow,.85);
            }
        } else {
            box(Tile.VOXEL,p.add(y.scale(.14)),x.scale(.15),y.scale(.45),z.scale(.063),glow,.72);
            taper(p.add(y.scale(.59)),p.add(y.scale(.92)),x,z.scale(.46),.15,.012,core,.97);
            bar(p.subtract(y.scale(.28)),p.add(y.scale(.8)),scale*.056,core,1);
        }
    }

    private void cleave() {
        boolean fire=style==IGNIS, heavy=style==FERROUS_WROUGHTNAUT;
        double facing=atan2(forward.z,forward.x);
        double radius=SkillPath.RADIUS*travel;
        Vec3 contact=path.sweep(travel,facing);
        // The heavy axe traces a vertical quarter-circle with its foot on the moving damage front.
        if (heavy) {
            Vec3 foot=floor.add(forward.scale(radius));
            Vec3 prev=foot;
            for (int i=1;i<=24;i++) {
                double f=i/24., a=f*1.86;
                Vec3 p=foot.add(forward.scale(3*(cos(a)-1))).add(0,4.6*sin(a),0);
                Vec3 w=forward.scale(.53*sin(PI*f)+.04).add(0,.12,0);
                strip(Tile.SLASH,prev,p,w,w,glow,.96);
                bar(prev,p,.27*(1-f)+.035,core,.96);
                bar(prev.add(side.scale(.1)),p.add(side.scale(.1)),.35*(1-f),glow,.42);
                prev=p;
            }
            weapon(contact.add(0,1.32*(1-travel),0),forward.scale(.8).add(0,-.6,0),
                forward.scale(.6).add(0,.8,0),1.48,true);
            disk(Tile.CRATER,foot,1+3*travel,0,glow,.9);
            rubble(foot,impact,0x796058);
            return;
        }
        double half=acos(min(1,.14/max(.14,path.aim().horizontalDistance())));
        double edge=(age*.075)%1;
        for (int i=0;i<36;i++) {
            double f=i/36., a=facing+half*(2*f-1), b=a+half/18;
            Vec3 p=path.sweep(travel,a), q=path.sweep(travel,b);
            double h=sin(PI*(f+.014));
            Vec3 w=radial(a).scale(.74*h), v=radial(b).scale(.74*h);
            Vec3 lift=Y.scale((fire?1.8:.88)*pow(f,3));
            p=p.add(lift); q=q.add(lift);
            if (i%4==0) halo(p,1.47,glow,.61);
            strip(Tile.SLASH,p,q,w,v,glow,.94);
            strip(Tile.SLASH,p.add(0,.18,0),q.add(0,.18,0),w.scale(.68),v.scale(.68),core,.64);
            bar(p.add(w),q.add(v),.19*h+.025,core,.93);
            bar(p.subtract(w),q.subtract(v),.14*h, dark,.8);
            if (i%3==0) crystal(p,p.add(0,.25+max(0,1-abs(f-edge)*6)*1.15,0),.11,glow,core,.89);
        }
        for (int i=0;i<4;i++) {
            double a=spin*.8+i*PI/2;
            Vec3 d=radial(a), tangent=radial(a+PI/2);
            if (fire) {
                Vec3 p=d.scale(2.15).add(0,-.4+.22*sin(a*2),0);
                box(Tile.VOXEL,p,tangent.scale(.6),Y.scale(.73),d.scale(.035),dark,.18);
                plane(Tile.SHIELD,p.add(d.scale(.04)),tangent.scale(.6),Y.scale(-.73),core,1);
                crystal(p.add(0,-1,0),p.add(0,-.64,0),.15,glow,core,.92);
            } else {
                Vec3 p=contact.add(d.scale(2.44)).add(0,.87+.62*cos(a),0);
                weapon(p,tangent,Y,1.12,false);
            }
        }
    }

    private void rubble(Vec3 p, double progress, int color) {
        for (int i=0;i<14;i++) {
            Vec3 d=radial(i*TAU/14), t=radial(i*TAU/14+PI/2);
            Vec3 q=p.add(d.scale(1.44+progress*1.14)).add(0,.13+sin(progress*PI)*(.45+i%3*.25),0);
            box(Tile.VOXEL,q,d.scale(.36),Y.scale(.16),t.scale(.39),color,progress);
            cube(q.add(d.scale(.53)).add(0,.42+.6*sin(spin+i),0),.16,glow,progress);
        }
    }

    private void volcano() {
        double r=SkillPath.RADIUS*travel;
        disk(Tile.CRATER,floor,r*1.35,.2,glow,1);
        ring(floor.add(0,.08,0),X,Z,r,.13,0,32,core,.99);
        for (int i=0;i<8;i++) {
            double a=i*PI/4;
            Vec3 d=radial(a), p=floor.add(d.scale(r*.93));
            Vec3 tip=p.add(d.scale(.8)).add(0,(2.2+.84*sin(i*7))*rise,0);
            crystal(p,tip,.58,dark,glow,1);
            halo(tip,1.64,glow,.73);
            Vec3 axis=tip.subtract(p);
            for (int j=0;j<4;j++) {
                double w=.42-.068*j;
                Vec3 q=p.add(axis.scale(.11+j*.215));
                box(Tile.VOXEL,q,d.scale(w),axis.scale(.084),d.cross(Y).scale(w),j==3?core:dark,1);
                bar(q.add(d.scale(w)),q.add(d.scale(w)).add(axis.scale(.2)),.085,glow,1);
            }
            crystal(p.add(d.scale(-.45)),p.add(0,1.28*rise,0),.27,glow,core,.93);
        }
        sparks(floor,r+1,3.5,36,glow);
    }

    private void singularity() {
        Vec3 center=end.add(0,.44,0);
        double r=1.02+.14*sin(age*.68);
        orb(center,r,dark,glow,1);
        for (int i=-1;i<=1;i+=2) {
            Vec3 u=radial(spin*.67+i), v=u.cross(Y).scale(.73).add(0,i*.68,0);
            ring(center,u,v,r*1.94,.093,spin*i,32,glow,.87);
        }
        for (int i=0;i<6;i++) {
            double f=(age*.041+i/6.)%1;
            Vec3 p=center.add(radial(i*TAU/6+spin).scale(4.1-3*f)).add(0,sin(4*i+spin),0);
            double w=.31*(1-f*.6);
            box(Tile.VOXEL,p,radial(spin).scale(w),Y.scale(.7*w),radial(spin+PI/2).scale(w*1.39),dark,1);
            bar(p,p.lerp(center,.19),.069,glow,.73);
        }
        disk(Tile.VORTEX,targetFloor,3.96,-spin,glow,.75);
    }

    private void maelstrom() {
        double h=6.7*rise+.2;
        disk(Tile.RUNES,targetFloor,3.5,spin*.32,glow,.97);
        disk(Tile.RUNES,end.add(0,h,0),4,-spin*.39,glow,.95);
        disk(Tile.RUNES,end.add(0,h*.54,0),2.55,spin*.58,glow,.73);
        for (int i=0;i<4;i++) {
            Vec3 last=targetFloor;
            for (int j=0;j<=52;j++) {
                double f=j/52., a=i*PI/2+f*TAU*2-spin*1.6;
                Vec3 d=radial(a);
                Vec3 p=targetFloor.lerp(end.add(0,h,0),f).add(d.scale(.43+2.48*f*f+.25*sin(14*f)));
                if (j>0) {
                    strip(Tile.SLASH,last,p,Y.scale(.68),Y.scale(.68),i%2==0?dark:0x5864ee,.91);
                    bar(last,p,.093+.09*f,i%2==0?core:0xbdaaff,.85);
                }
                if (j%6==0) cube(p.add(d.scale(.38)),.18,core,.87);
                last=p;
            }
        }
        sparks(targetFloor,3.4,5.4,30,core);
    }

    private void sandWave() {
        disk(Tile.RUNES,floor.lerp(targetFloor,travel*.57),4.14,spin*.32,glow,1);
        for (int i=-1;i<=1;i++) {
            double f=travel*(1-.18*abs(i));
            Vec3 base=path.front(f,3*i,false);
            for (int j=0;j<=16;j++) {
                double a=3.92*j/16., w=.23+.16*sin(a*.78);
                Vec3 p=base.add(forward.scale(1.8*sin(a)-.65)).add(0,(1-cos(a))*rise*(1.63-.29*abs(i))-.42,0);
                box(Tile.VOXEL,p,side.scale(w),Y.scale(w),forward.scale(w),mix(dark,core,.45+.4*sin(j*7)),1);
                if (j<11) cube(p.add(side.scale(.47)),w*1.4,core,.85);
            }
            sparks(base,1.37,3.5,10,core);
        }
    }

    private void tempest() {
        Vec3 cloud=end.add(0,7.4,0);
        disk(Tile.VORTEX,cloud,4.28,spin,glow,.84);
        ring(cloud,X,Z,2.86,.35,spin,28,dark,.72);
        ring(cloud.add(0,-.24,0),X,Z,2.45,.14,-spin,24,core,.94);
        for (int i=0;i<5;i++) {
            Vec3 base=path.storm(i), tip=base.add(0,8*(1-travel),0);
            Vec3 x=radial(i*1.33+.18*sin(spin));
            Vec3 joint=tip.add(0,.91,0);
            bar(joint,joint.add(0,2.72,0),.17,dark,1);
            bar(joint.add(x.scale(.085)),joint.add(x.scale(.085)).add(0,2.69,0),.05,core,1);
            bar(joint.subtract(x.scale(.49)),joint.add(x.scale(.49)),.18,glow,1);
            for (int j=-1;j<=1;j++) {
                Vec3 q=joint.add(x.scale(.45*j));
                bar(q,q.add(0,-.54,0),.132,glow,1);
                crystal(q.add(0,-.45,0),q.add(0,-.96+.13*abs(j),0),.16,glow,core,1);
            }
            disk(Tile.SHOCK,base.add(0,targetFloor.y-end.y,0),1.18+impact*.58,spin,glow,.61+.39*impact);
            bolt(cloud.add(x.scale(2.5)),tip.add(0,1.21,0),i+floor(age/2),glow,.82);
            if (impact>0) bolt(base.add(0,.48,0),path.storm((i+1)%5).add(0,.48,0),i+floor(age/2),core,impact);
        }
    }

    private void meteor() {
        boolean fist=style==GAUNTLET, ice=style==ALPHA_YETI;
        Vec3 p=end.add(0,8*(1-travel)+(fist?1.15:1),0);
        double a=travel*2.5;
        Vec3 x=radial(a), z=radial(a+PI/2);
        disk(fist?Tile.CRATER:Tile.SHOCK,targetFloor,3.25+1.78*impact,a*.21,glow,.48+.52*impact);
        for (int i=0;i<9;i++) {
            Vec3 d=radial(i*2.4);
            Vec3 q=p.add(d.scale(.81)), tip=q.add(0,2.4+sin(i*17+age*.68),0).subtract(forward.scale(.78));
            crystal(q,tip,.42,glow,core,.78*(1-impact));
            strip(Tile.BEAM,p,tip.add(0,1.8,0),d.scale(1.29),d.scale(.1),glow,.82*(1-impact));
        }
        halo(p,3.42,glow,.59);
        if (fist) {
            // Braced wrist, glowing seams, four curled knuckles and a folded thumb.
            box(Tile.VOXEL,p.add(0,.82,0),side.scale(.85),Y.scale(.68),forward.scale(.66),dark,1);
            box(Tile.VOXEL,p,side.scale(1.21),Y.scale(.78),forward.scale(.81),glow,1);
            for (int i=0;i<4;i++) {
                Vec3 q=p.add(side.scale((i-1.5)*.62));
                box(Tile.VOXEL,q.add(forward.scale(.43)),side.scale(.28),Y.scale(.86),forward.scale(.51),dark,1);
                box(Tile.VOXEL,q.add(0,-.74,0),side.scale(.274),Y.scale(.35),forward.scale(.85),dark,1);
                box(Tile.VOXEL,q.add(forward.scale(.954)).add(0,-.38,0),side.scale(.205),Y.scale(.17),forward.scale(.035),core,1);
                box(Tile.VOXEL,q.add(forward.scale(-.67)),side.scale(.275),Y.scale(.64),forward.scale(.21),dark,1);
            }
            bar(p.add(side.scale(1.29)),p.add(side.scale(.65)).subtract(forward.scale(1.09)),.64,dark,1);
            rubble(targetFloor,impact,dark);
        } else if (ice) {
            Vec3 v=orbit(Y,z,.51*travel);
            box(Tile.ICE,p,x.scale(1.13),v.scale(1.13),x.cross(v).scale(1.13),glow,.79);
            box(Tile.ICE,p,x.scale(.82),v.scale(.82),x.cross(v).scale(.82),dark,.77);
            for (int i=-1;i<=1;i+=2) for (int j=-1;j<=1;j+=2) {
                Vec3 edge=p.add(x.scale(1.13*i)).add(v.scale(1.13*j));
                bar(edge.subtract(x.cross(v).scale(1.13)),edge.add(x.cross(v).scale(1.13)),.067,core,.96);
            }
        } else {
            orb(p,1.41,dark,glow,1);
            for (int j=0;j<5;j++) {
                double w=.91-.165*j;
                box(Tile.VOXEL,p.add(0,.65+.36*j,0),x.scale(w),Y.scale(.23),z.scale(w),mix(glow,core,j*.19),.97);
            }
            ring(p,x,Y,1.4,.12,spin,24,glow,.93);
        }
        if (impact>0) {
            double f=ease((age-10)/15);
            for (int i=0;i<21;i++) {
                Vec3 q=targetFloor.add(radial(i*2.4).scale(1.18+f*(2+i%3))).add(0,.18+sin(PI*f)*(1+i%4*.55),0);
                double w=.1+.05*(i%4);
                box(ice?Tile.ICE:Tile.VOXEL,q,x.scale(w),z.scale(w),Y.scale(w),i%2==0?core:glow,impact);
            }
        }
    }

    private void pillars() {
        double height=.12+4.48*rise;
        for (int i=0;i<5;i++) {
            double a=i*TAU/5;
            Vec3 x=radial(a), z=radial(a+PI/2), base=targetFloor.add(x.scale(2.54));
            Vec3 p=base.add(0,height*.5,0);
            box(Tile.VOXEL,base.add(0,.24,0),x.scale(.72),Y.scale(.28),z.scale(.72),dark,1);
            box(Tile.VOXEL,p,x.scale(.46),Y.scale(height*.5),z.scale(.46),dark,1);
            taper(base.add(0,height,0),base.add(0,height+.96,0),x,z,.47,.012,0x5b397e,1);
            for (int j=0;j<4;j++) {
                Vec3 d=radial(a+j*PI/2);
                plane(Tile.GLYPH,p.add(d.scale(.469)),d.cross(Y).scale(.4),Y.scale(-height*.42),glow,1);
                bar(base.add(d.scale(.66)),base.add(d.scale(.66)).add(0,height,0),.046,glow,.91);
            }
            Vec3 q=base.add(0,height*.69,0);
            bolt(q,targetFloor.add(radial(a+TAU/5).scale(2.54)).add(0,height*.69,0),i+floor(age/2),glow,.94);
            disk(Tile.CRATER,base,1.66,a,glow,.96);
        }
        disk(Tile.STAR,targetFloor.add(0,.015,0),3.82,-spin*.22,glow,.66);
    }

    private void lotus() {
        Vec3 root=targetFloor;
        double bloom=ease(age/14);
        for (int layer=0;layer<2;layer++) for (int i=0;i<8;i++) {
            double a=(i+.5*layer)*PI/4+.12*spin;
            Vec3 d=radial(a), x=radial(a+PI/2);
            for (int j=0;j<10;j++) {
                double t=(j+.5)/10, w=.13+.54*sin(t*PI);
                double angle=(1-bloom)*1.24+.22+layer*.54+.27*sin(t*PI);
                Vec3 axis=d.scale(cos(angle)).add(0,sin(angle),0);
                double len=3.45-.53*layer;
                Vec3 p=root.add(axis.scale(len*t)).add(d.scale(.14)).add(0,.21+layer*.23+t*t*.7,0);
                box(Tile.VOXEL,p,x.scale(w),Y.scale(.125),axis.scale(.242),mix(0xbe216f,core,t*.92),.92);
                for (int edge=-1;edge<=1;edge+=2) {
                    Vec3 rim=p.add(x.scale(w*edge)).add(0,.13,0);
                    plane(Tile.VOXEL,rim,axis.scale(.246),x.scale(.068),core,.91);
                }
                if (j==7) halo(p,1.14,glow,.46);
            }
        }
        orb(root.add(0,1.04,0),.72,core,glow,.94);
        for (int i=0;i<7;i++) {
            Vec3 d=radial(i*TAU/7), x=d.cross(Y), prev=root;
            for (int j=1;j<=18;j++) {
                double f=j/18., curl=6*f+spin*.48;
                Vec3 q=root.add(d.scale(3.1*f+.48*sin(curl))).add(x.scale(.48*cos(curl)))
                    .add(0,.22+rise*(f*(i%2==0?4.1:1.26)+.55*sin(8*f)),0);
                bar(prev,q,.24-.14*f,dark,1);
                if (j%3==0) crystal(q,q.add(x.scale(.36)).add(0,.27,0),.085,dark,glow,.99);
                prev=q;
            }
        }
        sparks(root,3.7,4.2,29,glow);
    }

    private void solar() {
        disk(Tile.SUN,targetFloor,4.4,.39*spin,glow,1);
        disk(Tile.RUNES,targetFloor.add(0,.035,0),2.38,-spin*.4,core,.9);
        Vec3 top=end.add(0,12,0);
        for (int i=0;i<4;i++) {
            Vec3 x=radial(spin+i*.42), z=x.cross(Y);
            double r=.38+i*.31;
            taper(targetFloor,top,x,z,r,r*.87,i==0?core:glow,i==0?.94:.19);
            strip(Tile.BEAM,targetFloor,top,x.scale(2.3),x.scale(1.7),core,.69);
        }
        for (int i=0;i<12;i++) {
            Vec3 d=radial(i*PI/6+spin*.4), p=targetFloor.add(d.scale(2.8));
            crystal(p,p.add(d.scale(.56)).add(0,1.24+.39*sin(i+spin),0),.13,glow,core,.95);
        }
        for (int i=0;i<6;i++) halo(targetFloor.lerp(top,i/6.),3.1,glow,.56);
        sparks(targetFloor,3.2,9,45,glow);
    }

    private void glacier() {
        for (int i=0;i<6;i++) {
            double t=(i+1)/6., h=ease((travel-t+.16)*6.25);
            if (h==0) continue;
            Vec3 base=floor.lerp(targetFloor,t);
            Vec3 tip=path.front(t,0,false).add(forward.scale(.84)).add(0,1.54+t*1.19,0);
            crystal(base,base.lerp(tip,h),.72,dark,glow,.79);
            for (int j=-1;j<=1;j+=2) {
                Vec3 p=base.add(side.scale(j*.82));
                crystal(p,p.lerp(tip.add(side.scale(j*1.47)).add(0,-1,0),h),.48,glow,core,.8);
                box(Tile.ICE,p,side.scale(.58),Y.scale(.19*h),forward.scale(.69),glow,.74);
            }
            sparks(base,1.36,2,6,core);
        }
    }

    private void soulFire() {
        Vec3 front=path.front(travel,0,false);
        for (int i=0;i<30;i++) {
            double f=i/30., a=2.82*(f-.5), b=a+2.82/30;
            Vec3 d=orbit(forward,side,a), v=orbit(forward,side,b);
            Vec3 p=front.add(d.subtract(forward).scale(2.42)), q=front.add(v.subtract(forward).scale(2.42));
            strip(Tile.SLASH,p,q,d.scale(.65),v.scale(.65),glow,.98);
            bar(p.add(d.scale(.48)),q.add(v.scale(.48)),.14,core,.97);
            bar(p.add(0,.14,0),q.add(0,.14,0),.19,dark,.79);
            if (i%2==0) {
                double h=1.25+.71*sin(i*17+age*.42);
                for (int j=0;j<6;j++) {
                    double w=.21-j*.029;
                    Vec3 flame=p.add(side.scale(.11*sin(j+i+spin))).add(0,j*h/6,0);
                    block(flame,w,h*.23,w,j<2?core:j<4?glow:dark,.93);
                }
            }
        }
        disk(Tile.VORTEX,floor.lerp(targetFloor,travel),2.47,-spin,glow,.63);
    }

    private void jaws() {
        disk(Tile.VORTEX,targetFloor,4.22,-spin,glow,.9);
        ring(targetFloor.add(0,.18,0),X,Z,3.56,.17,spin,32,core,.89);
        for (int i=0;i<6;i++) {
            double a=i*PI/3, open=sin(age*.27)*.17;
            Vec3 d=radial(a), x=d.cross(Y), root=targetFloor.add(d.scale(2.86));
            for (int j=0;j<8;j++) {
                double f=(j+.5)/8, w=.72-.59*f;
                Vec3 p=root.add(d.scale((.56+open)*sin(f*PI)-.58*f*f)).add(0,2.78*f*rise,0);
                box(Tile.VOXEL,p,x.scale(w),Y.scale(.23),d.scale(.42-.31*f),j%2==0?glow:0xe6bd79,1);
                if (j%2==0) crystal(p,p.subtract(d.scale(.76)).add(0,.43,0),.18,dark,core,1);
            }
        }
        sparks(targetFloor,4.2,2.4,34,glow);
    }

    private void kraken() {
        Vec3 center=end.add(0,.67,0);
        orb(center,1.48,0x0a0d26,0x6358ae,1);
        ring(center,side,up,1.34,.076,spin,24,0x7c7ece,.8);
        for (int i=0;i<6;i++) {
            Vec3 d=radial(i*PI/3+spin*.11), x=d.cross(Y);
            Vec3 last=targetFloor.add(d.scale(.47));
            for (int j=1;j<=22;j++) {
                double f=j/22., w=.46-.35*f, a=f*5+spin*.69+i;
                Vec3 p=targetFloor.add(d.scale(.47+3.58*sin(2.42*f))).add(x.scale(.48*sin(a)))
                    .add(0,.12+rise*(3.3*f*f+.52*sin(f*7+i)+.48),0);
                if (j%5==0) halo(p,.78,glow,.4);
                bar(last,p,w*1.8,mix(dark,0x7163bf,.28+.61*f),1);
                if (j%2==0) {
                    cube(p.add(x.scale(w*.88)),w*.66,glow,1);
                    cube(p.add(d.scale(w*.91)),w*.48,core,.95);
                }
                last=p;
            }
        }
        sparks(targetFloor,3.8,3,16,glow);
    }

    private void serpents() {
        double r=SkillPath.RADIUS*travel;
        disk(Tile.VORTEX,floor,r,spin*.74,glow,.72);
        ring(floor.add(0,.1,0),X,Z,r,.13,spin,36,core,.94);
        for (int i=0;i<3;i++) {
            double a=i*TAU/3+spin*.35;
            Vec3 d=radial(a), x=d.cross(Y);
            Vec3 last=floor.add(d.scale(r*.68));
            for (int j=1;j<=24;j++) {
                double f=j/24., t=f*TAU*1.23;
                Vec3 p=floor.add(radial(a+(1-f)*1.8).scale(r*(.76+.18*sin(t))))
                    .add(0,.14+rise*(3.32*f+.28*sin(t)),0);
                bar(last,p,.49-.18*f,glow,.61);
                cube(p.subtract(d.scale(.17)),.17,core,.72);
                last=p;
            }
            Vec3 p=last.subtract(d.scale(.4));
            box(Tile.VOXEL,p,x.scale(.44),Y.scale(.26),d.scale(.66),glow,.79);
            box(Tile.VOXEL,p.add(0,-.43,0),x.scale(.36),Y.scale(.1),d.scale(.56),dark,.75);
            for (int j=-1;j<=1;j+=2) {
                cube(p.add(x.scale(j*.4)).subtract(d.scale(.28)).add(0,.1,0),.17,core,1);
                Vec3 fang=p.add(x.scale(.24*j)).subtract(d.scale(.56)).add(0,-.21,0);
                crystal(fang,fang.add(0,-.34,0),.09,core,0xffffff,1);
            }
        }
    }

    private void spores() {
        Vec3 center=floor.lerp(targetFloor,travel);
        double r=.84+travel*2.11;
        disk(Tile.SHOCK,center,r*1.28,spin*.16,core,1);
        disk(Tile.FLOWER,center.add(0,.015,0),r*1.12,0,dark,1);
        for (int i=0;i<8;i++) {
            double a=i*PI/4;
            Vec3 p=center.add(radial(a).scale(r));
            double h=.12+.68*rise+.4*abs(sin(age*.24+i));
            block(p.add(0,h/2,0),.32,h,.32,core,1);
            Vec3 cap=p.add(0,h,0);
            block(cap,.97,.26,.97,dark,1);
            block(cap.add(0,.2,0),.69,.24,.69,0xff3534,1);
            for (int j=0;j<4;j++) {
                Vec3 d=radial(j*PI/2);
                cube(cap.add(d.scale(.453)),.14,core,1);
                block(cap.add(d.scale(.22)).add(0,.33,0),.135,.043,.135,core,1);
            }
            sparks(cap,.61,2.4,5,glow);
        }
    }

    private void armory() {
        Vec3 center=end.add(0,.85,0);
        double r=.42+3.13*rise;
        for (int i=0;i<3;i++) {
            Vec3 p=center.add(0,i*.37-.38,0);
            disk(Tile.VORTEX,p,r+.46,spin+i,glow,.39);
            ring(p,X,Z,r-.16*i,.092,spin+i,28,i==0?core:glow,.79);
        }
        for (int i=0;i<6;i++) {
            Vec3 d=radial(spin*1.34+i*PI/3);
            Vec3 p=center.add(d.scale(r*.83)).add(0,.51*sin(i+spin),0);
            weapon(p,d,orbit(Y,d.cross(Y),spin+i),1.39,i%2!=0);
        }
        sparks(targetFloor,r,2.5,24,glow);
    }

    private void aurora() {
        Vec3 sky=end.add(0,7.24,0);
        for (int i=0;i<36;i++) {
            double a=TAU*i/36, b=TAU*(i+1)/36;
            Vec3 p=sky.add(radial(a).scale(3.81+.51*sin(a*4+spin))).add(0,.46*sin(3*a+spin),0);
            Vec3 q=sky.add(radial(b).scale(3.81+.51*sin(b*4+spin))).add(0,.46*sin(3*b+spin),0);
            quad(Tile.AURORA,p.add(0,2.72,0),q.add(0,2.72,0),q,p,0xffffff,.69+.27*sin(i+spin));
            bar(p,q,.087,i%3==0?dark:glow,.93);
        }
        for (int i=0;i<6;i++) {
            // Five damage columns. The central column splits into a matching pair of spears.
            Vec3 base=path.storm(i%5);
            if (i%5==0) base=base.add(side.scale(i==0?.46:-.46));
            Vec3 dir=radial(i*TAU/6).scale(.25).add(0,1,0);
            Vec3 tip=base.add(0,8*(1-travel),0);
            crystal(tip.add(dir.scale(2.68)),tip,.36,dark,glow,.93);
            bar(tip.add(dir.scale(2.33)),tip,.083,core,1);
            strip(Tile.BEAM,tip,tip.add(dir.scale(4.38)),side.scale(.47),side.scale(.04),glow,.72);
            Vec3 baseFloor=base.add(0,targetFloor.y-end.y,0);
            disk(Tile.SHOCK,baseFloor,1.32,spin*.3,glow,impact);
            if (impact>0) {
                burst(base,.9,glow,impact);
                sparks(baseFloor,1.26,1.59,9,core);
            }
        }
    }
}
