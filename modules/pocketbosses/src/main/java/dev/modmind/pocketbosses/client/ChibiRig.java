package dev.modmind.pocketbosses.client;

import java.util.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import dev.modmind.pocketbosses.Signature;
import static dev.modmind.pocketbosses.Signature.*;

/**
 * Coordinates are in pixels, Y down, front along -Z. Each material has a 32x16
 * UV island. Small ornament parts use their own pivots inside the moving bones.
 */
final class ChibiRig {
    static final int[] SIDES={-1,1};
    static final class Bone {
        final List<ModelPart.Cube> cubes=new ArrayList<>();
        final Map<String,ModelPart> children=new LinkedHashMap<>();
        final ModelPart part=new ModelPart(cubes,children);
        final float x,y,z;
        Bone(float x,float y,float z) {
            this.x=x; this.y=y; this.z=z;
            part.setPos(x,y,z);
        }
        Bone joint(String name,double x,double y,double z) {
            var node=new Bone((float)x,(float)y,(float)z);
            children.put(name,node.part);
            return node;
        }
        Bone box(int mat,double x,double y,double z,double w,double h,double d) {
            if (w+d>16 || h+d>16) throw new IllegalArgumentException("UV overflow "+w+" x "+h+" x "+d);
            cubes.add(new ModelPart.Cube(mat%2*32,mat/2*16,(float)(x-w/2),(float)(y-h/2),(float)(z-d/2),
                (float)w,(float)h,(float)d,0,0,0,false,64,64,EnumSet.allOf(Direction.class)));
            return this;
        }
        void tilt(int mat,double x,double y,double z,double w,double h,double d,double angle) {
            var b=joint("detail_"+children.size(),x,y,z);
            b.part.zRot=(float)angle;
            b.box(mat,0,0,0,w,h,d);
        }
    }

    final Signature type;
    float restingY=Float.NaN;
    final Bone root=new Bone(0,16,0), head=root.joint("head",0,-5,-.5);
    final List<Bone> arms=new ArrayList<>(),legs=new ArrayList<>(),wings=new ArrayList<>(),
        tails=new ArrayList<>(),orbit=new ArrayList<>();
    ChibiRig(Signature type) {
        this.type=type;
        switch(type) {
            case ENDER_DRAGON,INFERNAL_DRAGON -> dragon();
            case WITHER -> wither();
            case ELDER_GUARDIAN -> guardian();
            case THE_LEVIATHAN,NAGA,SANDWORM,SCYLLA -> serpent();
            case GAUNTLET -> gauntlet();
            case OBSIDILITH -> monolith();
            case VOID_BLOSSOM -> blossom();
            case KRAKEN,UR_GHAST -> tentacles();
            case HYDRA -> hydra();
            default -> humanoid();
        }
    }
    private Bone bone(List<Bone> group,String name,double x,double y,double z) {
        Bone b=root.joint(name+group.size(),x,y,z);
        group.add(b);
        return b;
    }
    private void eyes(Bone h,double y,double z,double spacing) {
        for (int side:SIDES) {
            double x=side*spacing;
            h.box(3,x,y,z,2.5,2.55,.48).box(7,x,y+.12,z-.26,1.84,1.97,.22)
             .box(4,x,y+.45,z-.4,1.65,.9,.17).box(5,x-.38,y-.38,z-.52,.66,.68,.19)
             .box(3,x+.39,y-.32,z-.45,.46,.67,.17);
        }
    }
    private void face(int mat) {
        head.box(mat,0,0,0,9,7.5,7);
        eyes(head,.55,-3.53,2.43);
    }
    private void horns(Bone h,int base,int tip) {
        for (int s:SIDES) {
            h.tilt(base,s*4.85,-2.15,0,2.8,1.9,2,s*-.48);
            h.tilt(base,s*5.9,-3.35,0,1.5,2.4,1.6,s*.25);
            h.tilt(tip,s*5.8,-4.88,0,1,1.75,1,s*-.35);
        }
    }
    private void paws(double x,double z,int material) {
        for (int s:SIDES) {
            Bone leg=bone(legs,"foot",x*s,4,z);
            leg.box(material,0,1.55,0,2.55,3.1,2.75).box(1,0,3,-.62,2.9,1.9,3.5);
            for(int i=-1;i<2;i++) leg.box(2,i*.8,3.28,-2.38,.55,.72,.55);
        }
    }
    private void batWings(double y,double z) {
        for(int s:SIDES) {
            Bone wing=bone(wings,"wing",s*2.8,y,z);
            wing.tilt(1,2.35*s,-2,0,6.8,1.05,1.2,-s*.72);
            wing.tilt(1,6.9*s,-3.1,0,5.1,1,1.1,s*.31);
            for(int i=0;i<5;i++) {
                double height=4.5-Math.abs(i-2)*.68;
                wing.box(type==INFERNAL_DRAGON?2:0,(4.6+i)*s,-2.05+i*.27,0,1.1,height,.52);
            }
            wing.tilt(0,5.95*s,-1.75,-.43,.55,4.1,.55,-s*.46);
            wing.box(2,4.65*s,-4.05,0,1,1,1);
            wing.tilt(0,7.54*s,-1.86,-.38,.54,3.4,.52,-s*.74);
        }
    }
    private void dragon() {
        boolean fire=type==INFERNAL_DRAGON;
        head.part.setPos(0,-3,-3.35f);
        face(0);
        head.box(0,0,2,-4.78,5,2.25,3.2).box(3,0,3.15,-4.82,4.8,.55,3.1)
            .box(1,0,3.65,-4.7,4.35,.65,2.9);
        for(int s:SIDES) {
            head.box(3,s*1.65,1.65,-6.45,.66,.62,.25);
            head.tilt(1,2.75*s,-4.17,1,1.25,2.45,1.25,s*.3);
            if(fire) {
                head.box(4,s*3.16,-5.63,1,.89,1.1,.9).box(5,1.7*s,3.08,-6,.5,.8,.55);
                head.tilt(1,2.53*s,-.85,-3.85,2.7,.74,.65,-.26*s);
            }
        }
        root.box(0,0,2,.7,6.7,5.6,8).box(fire?7:1,0,2,-3.38,3.65,3.9,.74);
        for(int j=0;j<3;j++) root.box(fire?4:1,0,1+j,-3.8,3.1-j*.5,.45,.28);
        paws(2.1,-1.65,0);
        paws(2.1,3.32,0);
        batWings(1,1.8);
        for(int i=0;i<5;i++) {
            double w=2.85-i*.38;
            Bone tail=bone(tails,"tail",i*i*.19,2.5-i*i*.17,5.3+i*1.48);
            tail.box(0,0,0,0,w,w,2.05).box(i%2==0?7:1,0,-w*.6,0,.9,1,1);
        }
    }
    private void wither() {
        face(0);
        head.box(4,0,2.5,-3.65,3.65,.63,.39);
        for(int s:SIDES) {
            head.tilt(3,2.45*s,-.85,-3.87,2.85,.63,.56,-s*.24);
            var skull=bone(arms,"skull",s*6.86,-1.7,0);
            skull.box(1,0,0,0,4.4,4.5,4.2).box(3,0,.43,-2.16,4.22,2,.35)
                .box(2,0,1.58,-2.32,2.5,.44,.44);
            for(int a:SIDES) skull.box(4,a*1.13,.18,-2.38,1.17,.76,.35);
        }
        root.box(0,0,.27,0,13.4,1.75,2.55).box(0,0,3,0,1.7,6.8,2.2);
        for(int i=0;i<3;i++) for(int s:SIDES) root.box(1,s*2,1.78+i*1.62,0,2.2,.78,2);
        bone(tails,"spine",0,6,0).box(1,0,.58,.3,1.55,1.7,1.5);
    }
    private void guardian() {
        head.part.setPos(0,0,0);
        head.box(0,0,0,0,8,8,8).box(1,0,0,-4.15,6,5,.6).box(5,0,0,-4.54,4.9,4.1,.55)
            .box(4,0,0,-4.87,3,3,.25).box(3,0,-.23,-5.06,1.8,2,.22).box(5,-.45,-.65,-5.25,.82,.82,.2)
            .box(0,0,-2.64,-4.45,6.75,1.15,1.1);
        for(int a:SIDES) for(int b:SIDES) for(int c:SIDES)
            head.tilt(2,a*3.1,b*4.7,c*2.65,1.08,3,1.21,-a*b*.54);
        for(int s:SIDES) head.box(2,s*5,0,-2,2.3,1.1,1.1);
        bone(tails,"fin",0,0,4).box(1,0,0,1.5,3,3,4).box(0,0,0,4,2,1.8,2.5)
            .box(1,0,0,5.8,1,4,2).box(0,0,0,7,.65,5.8,1);
    }
    private void serpent() {
        boolean sand=type==SANDWORM, mer=type==SCYLLA;
        face(mer?5:0);
        if(type==NAGA) {
            head.box(1,0,-3.73,0,7.3,.79,5.72);
            for (int s:SIDES) head.box(2,3.97*s,1.44,-3.62,.82,1.02,.6);
            head.box(6,0,3.48,-6.42,.56,.22,2.3);
        }
        if(mer) {
            root.box(1,0,.67,0,4.8,3.8,3.6).box(6,0,2.47,0,5.1,.8,4);
            for(int s:SIDES) {
                head.box(0,4.3*s,.23,0,1.5,7.8,7.6).box(1,s*3,-3.15,-3.32,3.7,2,1.8);
                head.tilt(0,s*2,-2.68,-3.88,4,1,1,s*.55);
                head.box(6,s*3.75,-3.55,-3.9,.8,2,.8);
                bone(arms,"arm",s*3,0,0).box(5,0,1.33,0,1.5,3,1.72).box(6,0,2,0,1.78,.66,2);
            }
            head.box(0,0,-3.67,0,8.78,1.3,7.18).box(3,0,2.2,-3.67,1.27,.24,.39);
            for (int s:SIDES) {
                head.tilt(1,s*4.42,2.87,1.42,1.84,5.7,3.42,-s*.32);
                head.box(6,s*4.11,-2.56,-3.97,.64,1.59,.74);
                root.box(6,s*1.44,.52,-1.94,.85,.65,.47);
            }
            head.box(6,0,-2.45,-4,2.4,1.2,.65).box(4,0,-2.35,-4.47,.9,1,.42);
            weapon(arms.get(0),"trident");
        } else {
            head.box(0,0,2,-4.36,5.25,1.85,2.52).box(3,0,3.17,-4.5,5,.8,2.45)
                .box(2,0,3.85,-4.42,4.62,.67,2.42);
            for (int s:SIDES) {
                head.box(5,s*1.6,3.03,-5.67,.48,1.12,.52);
                head.tilt(1,s*2.5,-.92,-3.9,3,.7,.6,-s*.23);
                if (sand) head.box(2,s*3.03,2.93,-5.5,1.22,1.3,4.55).box(2,s*2.56,3.63,-7.7,1.45,1.1,1.68);
                else for(int i=0;i<3;i++) head.tilt(1,s*(4.93+i*.34),i*1.36-2,.7,2.5,.94,2.6,s*(i-1)*.37);
            }
            for(int i=0;i<3;i++) head.box(1,0,-4.21,i*2-1,1,1.35,1.2);
        }
        for(int i=0;i<8;i++) {
            double w=(sand?5.5:4.25)-i*.32;
            double t=i/7d;
            var coil=bone(tails,"coil",Math.sin(t*5)*1.4+t*t*(type==NAGA?7:5.8), (mer?3:1)+Math.sin(t*3.14)*(type==NAGA||sand?5.25:4.2),t*t*8.77);
            coil.box(i%2==0?0:1,0,0,0,w,w*.89,3.2).box(2,0,.35,-1.36,w*.68,w*.55,.35);
            if (!mer) coil.box(1,0,-w*.5,0,.8,1,.85);
        }
        if (!sand) for(int s:SIDES) tails.getLast().tilt(1,s*1.21,-.5,.7,1.7,3.75,1.12,s*.8);
        else for (int i=0;i<9;i++) root.box(1,Math.cos(i*.7)*4,7.52,Math.sin(i*.7)*3,1.7,1,1.7);
    }
    private void tentacles() {
        boolean giant=type==UR_GHAST;
        head.part.setPos(0,-2,0);
        face(0);
        head.box(1,0,-3.55,0,8,1.42,6.46);
        for(int s:SIDES) {
            head.tilt(1,2.44*s,-1,-3.9,2.95,.78,.78,s*.15);
            if (giant) head.box(2,s*2.6,2.5,-3.65,.66,2,.4);
            else for(int i=0;i<3;i++) head.box(i==1?7:1,4.51*s,-2+i,2-i*1.66,.35,.8,.83);
        }
        head.box(giant?3:1,0,2.2,-3.69,giant?2.1:1.43,giant?2:1.5,.66);
        if (!giant) {
            for(int s:SIDES) {
                head.box(7,s*2.72,-2.62,-3.57,.62,.71,.31);
                head.box(1,s*3.66,-3.75,.8,.83,.61,3.84);
            }
        }
        for(int i=0;i<(giant?9:8);i++) {
            double a=i*Math.PI/4;
            var tentacle=bone(tails,"tendril",giant?(i%3-1)*3:Math.cos(a)*2.96,1.36,giant?(i/3-1)*2.4:Math.sin(a)*2.96);
            var curl=tentacle.joint("curl",0,0,0);
            curl.part.yRot=(float)-a;
            curl.box(0,0,1.45,0,1.6,3.36,1.7);
            if (giant) curl.box(1,0,3.45,0,1.36,1.55+(i%3)*.74,1.44);
            else {
                curl.tilt(0,1,3.86,0,3.54,1.61,1.65,.55);
                curl.tilt(1,3.63,4.02,0,3.37,1.34,1.4,-.55);
                curl.box(1,5.01,1.94,0,1,2.85,1.2).box(2,4.64,.46,0,1.73,.72,1.06);
                for(int j=0;j<3;j++) curl.box(7,4.61,1.32+j*.78,-.58,.4,.49,.36);
                for(int k=0;k<3;k++) curl.box(7,1+k,4.42,0,.51,.48,.61);
            }
        }
    }
    private void hydra() {
        root.box(0,0,1.92,1,7.8,5.3,7.3);
        paws(2.35,-1.6,0); paws(2.35,3.45,0);
        for(int i=-1;i<=1;i++) {
            var h=i==0?head:bone(arms,"neck",5.6*i,-2.9,0);
            h.box(0,0,0,0,5.37,5.2,4.5).box(1,0,1.15,-3,4.5,1.8,2.43).box(2,0,2.45,-2.78,4,.56,2.1)
                .box(0,0,3.3,1,3.58,4.5,3.2);
            for(int s:SIDES) h.box(4,s*1.46,-.4,-2.33,1.33,.93,.42).box(5,s*1.65,2,-3.94,.5,.8,.53)
                .box(2,s*1.63,-3,1,.77,1.62,.87);
        }
    }
    private void gauntlet() {
        head.part.setPos(0,1,0);
        head.box(7,0,0,0,8,7,3.6);
        for(int s:SIDES) for(int t:SIDES) head.box(0,s*2.24,t*1.92,0,4.1,3.56,4.2);
        head.box(1,0,0,-2.24,6,5,.63).box(4,0,0,-2.66,4.6,3.4,.61)
            .box(3,0,0,-3.08,2.46,2.64,.44).box(5,-.74,-.74,-3.36,.8,.77,.29);
        for(int i=0;i<4;i++) {
            var finger=head.joint("digit"+i,(i-1.5)*2.18,-3.2,0);
            finger.part.zRot=(i-1.5f)*.16f;
            double h=i==1?2.65:i==3?1.5:2.13;
            finger.box(1,0,-h/2,0,1.99,h,2.5).box(4,0,-h-.2,0,1.78,.5,2)
                .box(0,0,-h-1.48,-.34,2.15,2.24,2.66).box(2,0,-h-2.5,-.3,1.69,.4,1.9);
        }
        head.tilt(1,-5,.2,0,2.36,3.71,2.6,-.75);
        head.tilt(0,-6.42,-1.75,-.25,2.22,2.9,2.36,-.28);
        for(int s:SIDES) head.box(0,s*1.78,4.47,0,3.25,1.75,3.35);
    }
    private void monolith() {
        head.part.setPos(0,0,0);
        head.box(0,0,0,0,7,9,6).box(1,0,4.76,0,8.25,1.5,7.23)
            .box(0,0,6,0,4.35,1.55,4.26).box(1,0,7.02,0,2.2,.85,2.1);
        for(int i=0;i<4;i++) head.box(i%2,0,-4.9-i*.88,0,6.21-i*1.59,1,5.5-i*1.4);
        for(int s:SIDES) {
            head.box(4,s*1.56,.54,-3.1,1.52,1.56,.39);
            head.tilt(7,s*.78,-2.5,-3.16,.54,2.13,.34,s*.7);
            for(int i=0;i<3;i++) head.box(7,s*3.55,i*2-2,i-1,.3,.78,1.6);
            for(int i=0;i<2;i++) bone(orbit,"shard",s*(5.78+i),s*2.5-i*4,i).tilt(1,0,0,0,1.3,1.94,1.37,.49*s);
        }
    }
    private void blossom() {
        head.part.setPos(0,-3,0);
        head.box(2,0,0,-1,7.6,6.6,5);
        eyes(head,.24,-3.56,2.12);
        head.box(3,0,1.6,-3.68,.76,.32,.25);
        for(int i=0;i<8;i++) {
            var p=head.joint("petal"+i,0,0,.61);
            p.part.zRot=i*.7853982f;
            p.box(1,0,-4.87,0,3.7,4.1,2.6).box(7,0,-6.99,0,2.88,1.34,2.21)
                .box(4,0,-7.79,0,1.47,.71,1.43).box(2,0,-5.38,-1.35,.57,2.53,.37);
        }
        root.box(0,0,3.4,0,1.6,8.3,1.76);
        for(int s:SIDES) {
            root.tilt(0,s*1.74,4+s,0,3.97,1.5,1.58,-s*.51);
            root.tilt(0,s*1.26,6.68,0,3.4,1.26,1.43,s*.43);
        }
    }
    private void weapon(Bone arm,String kind) {
        var w=arm.joint("weapon",-.76,3.7,-2.33);
        w.part.zRot=kind.equals("trident")?-.55f:-.48f;
        w.box(0,0,-1.5,0,.75,6,.76).box(6,0,1.59,0,1.12,.69,1.12);
        switch(kind) {
            case "axe" -> {
                w.box(2,0,-4.35,0,3.9,2,1.25).box(1,-2,-4.4,0,1.34,3.86,1.31)
                 .box(type==MALEDICTUS?4:2,-2.79,-4.44,0,.63,3.11,1.08);
            }
            case "trident" -> {
                w.box(6,0,-4.37,0,3.99,.73,.72);
                for(int i=-1;i<=1;i++) w.box(4,i*1.69,-5.82,0,.61,i==0?4.74:3.44,.64);
            }
            case "staff" -> {
                w.tilt(6,0,-5,0,2.48,2.48,1.73,.785);
                w.tilt(4,0,-5,-.92,1.42,1.42,.61,.785);
            }
            default -> w.box(6,0,-1.15,0,3.55,.72,.95).box(7,0,-4.48,0,1.54,6.11,.68)
                .box(4,-.57,-4.8,-.4,.45,5.7,.33).box(4,0,-7.68,0,.92,.84,.55);
        }
    }
    private void humanoid() {
        boolean frost=type==FROSTMAW || type==YETI || type==ALPHA_YETI;
        boolean skull=type==NIGHT_LICH || type==TWILIGHT_LICH;
        boolean plate=switch(type) {
            case IGNIS,UNDERWORLD_KNIGHT,FERROUS_WROUGHTNAUT,KNIGHT_PHANTOM,MALEDICTUS,NETHERITE_MONSTROSITY -> true;
            default -> false;
        };
        root.box(0,0,1.63,0,frost?7:5.9,5.89,4.83).box(1,0,3.68,0,6.3,.91,5.2);
        if (type!=IGNIS && type!=SNOW_QUEEN) paws(1.78,0,0);
        else root.box(1,0,4.6,0,6.87,1.78,5.4).box(7,0,6.18,0,3.42,2.2,2.5);
        for(int s:SIDES) {
            var arm=bone(arms,"arm",s*3.99,-.53,0);
            arm.box(0,0,1.75,0,2.22,4.1,2.6).box(1,0,3.68,-.3,2.69,1.92,3.2)
                .box(frost?0:2,0,4.55,-.48,2.31,.77,2.69);
            if (plate || type==ENDER_GUARDIAN || type==THE_HARBINGER) {
                arm.box(1,0,.43,0,3.1,1.91,3.54).box(2,0,1.3,0,3.28,.51,3.74);
                for (int i=-1;i<=1;i++) arm.box(0,i*.72,4.39,-1.93,.61,1.19,.8);
                root.box(1,s*1.47,.63,-2.51,2.67,1.55,.84);
            }
        }
        if (plate) {
            head.box(0,0,0,0,9,7.5,7).box(3,0,.7,-3.56,7.75,5.98,.38)
                .box(1,0,-2.33,-.5,1.39,4.37,7.63).box(2,0,-.38,-4.18,1.02,1.48,.77);
            eyes(head,.17,-3.81,2.15);
            for (int s:SIDES) {
                head.tilt(1,s*2.16,-1.07,-4.16,3.7,.86,.75,-s*.27);
                head.box(1,s*3.86,.88,-3.76,1.23,5.37,1.32).box(1,s*2.65,1.81,-4.01,2.72,.9,.89)
                    .box(1,s*1.76,2.75,-4.06,.87,2.17,.88);
                root.box(2,s*1.98,4.35,-2.74,1.17,1.52,.43);
            }
            horns(head,1,type==IGNIS?4:2);
            root.box(6,0,3.74,-2.75,1.65,1.13,.65);
            if (type!=NETHERITE_MONSTROSITY) weapon(arms.getFirst(),switch(type) {
                case MALEDICTUS,FERROUS_WROUGHTNAUT -> "axe"; default -> "blade";
            });
            if (type==MALEDICTUS || type==KNIGHT_PHANTOM || type==UNDERWORLD_KNIGHT) {
                root.box(0,0,1,2.96,7.61,6,.88);
                for(int s:SIDES) root.tilt(0,s*3.65,1.88,3,1.88,5.6,.89,-s*.28);
                root.box(4,0,.73,-3.06,1.08,1.08,.31);
            }
            if (type==IGNIS || type==KNIGHT_PHANTOM) for(int s:SIDES) {
                var shield=bone(orbit,"shield",s*8.24,-s*2.5,1.62);
                shield.box(6,0,0,0,3.4,4.26,.87).box(2,0,0,-.47,2.54,3.47,.46)
                    .box(7,0,.12,-.81,.56,2.43,.32).box(6,0,2.42,0,1.71,.92,.78);
            }
            if(type==IGNIS) for(int i=-2;i<=2;i++) head.tilt(i%2==0?4:7,i*1.2,-4.33,0,1.17,3.55-Math.abs(i),1.71,.26);
            if(type==NETHERITE_MONSTROSITY) {
                root.box(0,0,2.16,-2.11,6.87,3.09,2.51);
                for(int i=-2;i<=2;i++) root.tilt(4,i*1.1,2.1+(i%2)*.4,-3.45,.33,1.54,.34,(i%2==0?1:-1)*.83);
            }
        } else if (type==WARDEN) {
            head.box(0,0,0,0,9,7.5,7).box(1,0,-3,0,9.4,1.89,6.6).box(3,0,1,-3.68,5.45,2.2,.48)
                .box(1,0,2.01,-4,2.7,.5,.47);
            for(int s:SIDES) {
                head.tilt(1,5.46*s,-.94,0,3.6,1.3,1.5,-s*.41);
                head.box(7,6.96*s,-2.31,0,1.3,3.48,1.51).box(4,6.36*s,-4,0,2.17,.88,1.12);
                for(int i=0;i<3;i++) {
                    head.box(4,s*(5.5+i*.87),-.35-i*.25,-.19,.43,1.4+i*.19,.74);
                    root.tilt(2,s*2.19,i*1.51-.2,-2.69,2.41,.69,.67,-s*.22);
                }
            }
            root.tilt(4,0,1.19,-2.78,1.66,1.66,.55,.785);
            for(int s:SIDES) {
                head.box(1,s*2.67,1.68,-3.91,.89,1.79,.31);
                head.box(1,s*3.43,-1.07,-3.65,.52,.66,.34);
                head.box(4,s*6.88,-4.8,0,.63,.99,.66);
                root.box(7,s*.79,.58,-2.87,.84,.83,.38);
            }
        } else if (type==THE_HARBINGER || type==ENDER_GUARDIAN) {
            head.box(1,0,0,0,9,7.5,7).box(3,0,.38,-3.52,9,3,.54)
                .box(7,0,.42,-3.93,3.19,2.63,.63).box(4,0,.51,-4.34,2.19,1.69,.44)
                .box(5,-.63,.01,-4.6,.73,.69,.42).box(2,0,-2.7,-.54,2.3,2.51,7.67);
            root.box(4,0,1,-2.76,1.42,1.44,.7);
            for(int s:SIDES) {
                head.box(2,s*3.6,2,-3.88,1.83,2.79,1.41);
                if (type==THE_HARBINGER) root.box(0,6.36*s,-1.72,0,3.74,2.78,4.69)
                    .box(1,6.36*s,-1.72,-2.6,2.78,2.17,.77).box(4,6.36*s,-1.72,-3.11,1.36,1.22,.6);
                else for(int j:SIDES) bone(orbit,"crystal",s*7.45,j*3.6,0).tilt(4,0,0,0,1.69,1.69,1.69,.785);
            }
        } else {
            face(frost?0:skull || type==SNOW_QUEEN?1:type==UMVUTHI?6:0);
            if (frost) {
                head.box(5,0,2.21,-3.73,5.2,2.2,1.29).box(3,0,1.4,-4.52,1.61,.93,.71)
                    .box(3,0,2.61,-4.45,3.67,.33,.35);
                for (int s:SIDES) {
                    head.tilt(2,s*2.5,-.99,-3.78,2.95,.8,.81,-s*.16);
                    head.box(1,4.8*s,-.41,.34,1.62,2.46,2.6).box(5,1.63*s,2.29,-4.63,.52,.91,.56);
                    root.tilt(2,2.16*s,1.42,-2.45,2.63,3.09,1.21,.33*s);
                    for(int i=-1;i<=1;i++) arms.get(s<0?0:1).box(3,i*.71,4.5,-1.89,.4,.71,.58);
                }
                if(type!=YETI) horns(head,1,4);
                if (type==YETI || type==ALPHA_YETI) {
                    head.box(2,0,3.77,-3.43,2.76,1.31,1.26).box(2,0,4.51,-3.22,1.44,1,1.05);
                    for (int side:SIDES) {
                        head.tilt(2,side*3.69,2.59,-3.38,1.46,2.51,1.11,-side*.22);
                        root.tilt(1,side*5,-.05,0,1.1,3.1,1.05,side*.6);
                    }
                }
                if(type==FROSTMAW) root.box(7,0,2.6,-4,3.42,3.42,3.42).box(4,0,2.64,-5.78,2.41,2.51,.32);
                if(type==ALPHA_YETI) for(int s:SIDES) root.tilt(4,s*4,-1,1,1.22,4,1.4,s*.51);
            } else if (type==UMVUTHI) {
                for(int i=-6;i<=6;i++) {
                    var quill=head.joint("quill"+i,0,0,2.66);
                    quill.part.zRot=i*.29f;
                    quill.box(2,0,-5,0,1.65,4.93,.87).box(6,0,-7.27,0,1.53,1.99,.85)
                        .box(0,0,-8.13,0,1.06,1.4,.82);
                }
                head.box(1,0,1.86,-4.61,1.3,1.69,2.32).box(1,0,-1.41,-3.86,9.3,1.16,.85)
                    .box(6,0,-2.66,-4.14,2.29,2.67,1.1).box(4,0,-2.66,-4.76,.79,.84,.39);
                for(int s:SIDES) {
                    head.box(2,4.4*s,2,-1,1,4.54,1.25);
                    root.tilt(6,1.59*s,.21,-2.64,3.4,.83,.62,-s*.38);
                    root.tilt(1,2.2*s,3.98,-2.55,1.83,2.8,.62,-s*.22);
                }
                root.box(2,0,1,-2.66,1.04,1.08,.55).box(6,0,3.51,-2.82,1.44,1.11,.61);
                weapon(arms.getFirst(),"staff");
            } else if (type==ANCIENT_REMNANT || type==MINOSHROOM) {
                head.box(1,0,1.75,-5.12,5.6,2.31,3.87).box(3,0,3.36,-4.87,5.51,1,3.35)
                    .box(2,0,4.26,-4.77,5.31,1.06,3.32);
                for(int s:SIDES) head.box(3,s*1.64,1.54,-7.13,.83,.7,.31);
                if(type==MINOSHROOM) {
                    horns(head,2,5);
                    head.box(5,0,-4.61,0,1.54,2.2,1.47).box(1,0,-6.19,0,5.65,1.75,4.63)
                        .box(5,1.2,-6.16,-2.35,1.18,.84,.37);
                    weapon(arms.getFirst(),"axe");
                } else {
                    for(int i=-2;i<=2;i++) head.box(5,i,3.2,-6.83,.61,.93,.5);
                    for(int i=0;i<3;i++) root.box(1,0,i*.97+.22,-2.64,4.92-i,.56,.62);
                    for(int s:SIDES) head.box(6,s*2.01,-3.53,-3.66,1.42,1.69,.89);
                    head.box(4,0,-3.5,-4.36,.93,1.03,.4);
                    for(int s:SIDES) for(int i=0;i<7;i++) head.box(i%2==0?6:2,4.41*s,i-3,1,1.22,1,5.8);
                    head.box(6,0,-3.5,0,8.65,1.12,7.13).box(2,0,-3.76,-3.56,1.4,1.74,1.2);
                    for(int i=0;i<5;i++) bone(tails,"vertebra",0,2-i*.42,3+i*1.43).box(1,0,0,0,2.5-i*.33,2,1.81);
                }
            } else {
                head.box(6,0,-3.39,0,9.2,1.43,6.8).box(0,0,-3.36,-3.55,9.17,.68,.42);
                for(int i=-2;i<=2;i++) head.box(type==SNOW_QUEEN?4:6,i*2.05,-4.73,-3,1,2.85-Math.abs(i%2),1.01);
                head.tilt(4,0,-3.64,-4.18,1.76,1.76,.62,.785);
                if(type==SNOW_QUEEN) {
                    head.box(2,0,-2.32,-3.47,8.76,1.74,.61).box(3,0,2.12,-3.63,1.34,.28,.44);
                    for(int s:SIDES) {
                        head.box(2,s*4.3,.64,.53,1.26,7.27,6.52);
                        root.tilt(1,s*2.29,3.45,-.7,2.91,6.7,4.13,-s*.33);
                        root.tilt(4,s*4.35,5.13,1,1.54,3.93,1.17,s*.66);
                    }
                    root.tilt(4,0,.47,-2.64,1.25,1.25,.51,.78);
                }
                if (skull) {
                    head.box(3,0,1.91,-3.68,.77,.69,.32);
                    for(int i=-1;i<=1;i++) head.box(3,i*1.09,3.21,-3.63,.44,.96,.33);
                    for(int i=0;i<3;i++) root.box(1,0,i*1.1+.1,-2.58,3.6,.61,.43);
                }
                for(int s:SIDES) root.tilt(0,3*s,2.26,2.1,2.82,7.9,1.6,-s*.31);
                weapon(arms.getFirst(),"staff");
                if(type==TWILIGHT_LICH) for(int s:SIDES) bone(orbit,"mirror",s*6.8,0,0).box(6,0,0,0,2.3,3.9,.52).box(7,0,0,-.35,1.5,3,.42);
            }
        }
    }
}
