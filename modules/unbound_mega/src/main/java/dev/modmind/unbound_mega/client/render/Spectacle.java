package dev.modmind.unbound_mega.client.render;

import dev.modmind.unbound_mega.client.render.MachineRenderer.Draw;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import dev.modmind.unbound_mega.machine.*;
import static java.lang.Math.*;
import static net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;

final class Spectacle {
    private static final int CYAN=0xff65efff, GOLD=0xffffac35, VOID=0xffac55ff;

    private static void ring(Draw draw,double height,double radius,double angle,float width,int color) {
        var pose=draw.pose();
        pose.pushPose();
        pose.translate(0,height,0);
        draw.yaw(angle);
        for (int point=0;point<32;point++) {
            draw.yaw(PI/16);
            pose.pushPose();
            pose.translate(radius,0,0);
            draw.glow(0,width,width*1.4f,color);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void sphere(Draw draw,float center,float radius,int color) {
        for (int slice=-8;slice<8;slice++) {
            float fraction=(slice+.5f)/8;
            draw.glow(center+slice*radius/8,radius*(float)sqrt(1-fraction*fraction),radius/8,color);
        }
    }

    static void forge(Draw draw,MachineEntity machine,double time,float age) {
        if (age >= 0 && age < 72 && machine.getBlockPos().closerToCenterThan(
                net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), 56)) {
            OrbitalClient.burst = machine.lastPulseTick();
        }
    }

    static boolean deepShaft() {
        String type=TravelNetwork.view.getString("machine");
        return type.equals("mantle_drill") || type.equals("wormhole_tap");
    }

    static void harvest(Draw draw,double time,float age) {
        var view=TravelNetwork.view;
        String type=view.getString("machine");
        if (type.equals("mantle_drill") || type.equals("wormhole_tap")) {
            draw.pose().pushPose();
            draw.pose().mulPose(com.mojang.math.Axis.ZP.rotation(-3f/340));
            draw.tilt(1.0/340);
            shaft(draw,time,-340,342,type.equals("mantle_drill"));
            draw.pose().popPose();
            if (type.equals("wormhole_tap")) {
                arcs(draw,time,-2);
                arcs(draw,time,-14);
            }
            return;
        }
        draw.glow(-144,.43f,146,0x4134eeff);
        draw.glow(-144,.13f,146,0xcaffd076);
        double cycle=age>=0 && age<100?age:time;
        var pose=draw.pose();
        for (int ship=0;ship<4;ship++) {
            double phase=(cycle+ship*40)%160/160;
            double away=pow(sin(PI*phase),2);
            pose.pushPose();
            draw.yaw(phase*PI*2);
            pose.translate(.76+away*6,.88-86*away,0);
            float scale=(float)(.48+away*2);
            pose.scale(scale,scale,scale);
            draw.tilt(-tanh(9*sin(phase*2*PI))*1.35);
            draw.part("mining_shuttle",0,1,FULL_BRIGHT);
            for (int side=-1;side<=1;side+=2) {
                pose.pushPose();
                pose.translate(side*.56,.19,.75);
                draw.tilt(PI/2);
                draw.glow(0,.12f,1.6f,0x883bcaff);
                draw.glow(0,.06f,.82f,0xffcfffff);
                pose.popPose();
            }
            pose.popPose();
        }
        if (age>=0 && age<9) ring(draw,1,.68+age*.09,time,.09f,0xddacffff);
    }

    private static void shaft(Draw draw,double time,int start,int height,boolean drill) {
        var pose=draw.pose();
        pose.pushPose();
        draw.yaw(time*(drill?.15:-.05));
        pose.scale(drill?2.3f:1.2f,1,drill?2.3f:1.2f);
        int sections=max(1,height/10);
        float length=height/(float)sections;
        for (int section=0;section<sections;section++) {
            draw.yaw(.32);
            pose.pushPose();
            float taper=drill?1:.32f+.68f*min(1,section/3f);
            pose.scale(taper,1,taper);
            draw.part("piercer",start+section*length,length/2,FULL_BRIGHT);
            pose.popPose();
        }
        draw.glow(start,drill?.55f:.16f,height,drill?0x69ff2310:0x58ac49ff);
        for (int spark=0;spark<100;spark++) {
            double offset=(time*.85+spark*3.1)%height;
            pose.pushPose();
            draw.yaw(offset*.49+spark*PI);
            pose.translate(.65+.13*sin(spark+time),start+offset,0);
            draw.glow(0,.044f,1.23f,drill?(spark%2==0?GOLD:0xffff3312):(spark%2==0?VOID:CYAN));
            pose.popPose();
        }
        pose.popPose();
    }

    static void vortex(Draw draw,double time,double y,double radius) {
        var m=new org.joml.Matrix4f(draw.pose().last().pose()).translate(0,(float)y,0);
        new SpaceGeometry(draw.buffers().getBuffer(SpaceGeometry.solidLayer()),
                draw.buffers().getBuffer(SpaceGeometry.glowLayer()),m,time).vortex(radius);
    }

    static void anchor(Draw draw,boolean drill,double time,MachineEntity machine,boolean effects) {
        var pose=draw.pose();
        pose.pushPose();
        float width=drill?1.65f:1;
        pose.scale(width,1.75f,width);
        draw.part(drill?"drill_collar":"rift_pylon",0);
        pose.popPose();
        if (!effects) return;
        if (drill) beacons(draw,time,1.74,3.4,GOLD);
        if (!machine.built()) return;
        double age=max(0,time-machine.deployTick());
        double drop=240*(1-pow(min(1,age/35),3));
        double spin=machine.active()?time*3:time*.28;
        if (!drill) vortex(draw,time,55,19);
        pose.pushPose();
        pose.translate(0,drop,0);
        shaft(draw,spin,drill?2:0,drill?300:55,drill);
        if (!drill) {
            for (int j=0;j<138;j++) for (int strand=0;strand<2;strand++) {
                double y=j*.4;
                pose.pushPose();
                draw.yaw(y*.46+strand*PI+spin*.08);
                pose.translate(1+y*.035,y,0);
                draw.tilt(-atan(.46*(1+y*.035)));
                draw.glow(0,.118f,.4f*(float)hypot(1,.46*(1+y*.035)),strand==0?VOID:CYAN);
                pose.popPose();
            }
            arcs(draw,spin,4);
        }
        pose.popPose();
        if (age>=35 && age<56) {
            float wave=(float)(age-35);
            int alpha=(int)(245*(1-wave/21))<<24;
            ring(draw,2.4,1+wave*.79,time*.06,.26f,alpha|(drill?0xff8a24:0xa354ff));
            ring(draw,3.3,1+wave*.51,-time*.09,.18f,alpha|0x98fbff);
        }
    }

    private static void arcs(Draw draw,double time,double height) {
        var pose=draw.pose();
        for (int bolt=0;bolt<5;bolt++) {
            pose.pushPose();
            draw.yaw(bolt*1.257+time*.19);
            pose.translate(.32,height,0);
            draw.tilt(PI/2);
            for (int kink=0;kink<10;kink++) {
                double bend=sin(floor(time*.8)*13+kink*7+bolt);
                draw.tilt(bend);
                draw.glow(0,.025f,.23f,kink%3==0?CYAN:VOID);
                pose.translate(0,.21,0);
                draw.tilt(-bend);
            }
            pose.popPose();
        }
    }

    private static void beacons(Draw draw,double time,double radius,double height,int color) {
        var pose=draw.pose();
        for (int corner=0;corner<4;corner++) {
            pose.pushPose();
            draw.yaw(corner*PI/2);
            pose.translate(radius,height,radius);
            draw.glow(0,.125f,.17f,sin(time*.31+corner)>0?color:0x3bffffff);
            pose.popPose();
        }
    }

    static void pod(Draw draw,boolean sender,double time,float age,boolean effects) {
        var pose=draw.pose();
        draw.part(sender?"launch_gantry":"landing_deck",0);
        if (sender) {
            float gap=age>=0 && age<16?min(1,min(age,16-age)*.75f):0;
            for (int side=-1;side<=1;side+=2) {
                pose.pushPose();
                pose.translate(side*(.3+.55*gap),.56,0);
                pose.scale(.28f,.04f,.62f);
                draw.part("landing_deck",0);
                pose.popPose();
            }
            draw.part("elevator_pulley",2.47);
            if (age>=0 && age<16) {
                double height=.78-age*age*.29;
                draw.part("drop_pod",height,1,FULL_BRIGHT);
                if (effects) {
                    draw.glow((float)height+1.44f,.27f,6,0x882996ff);
                    draw.glow((float)height+1.44f,.14f,3,0xffeeffff);
                }
            } else draw.part("drop_pod",age>=16 && age<20?.78+(20-age)*.32:.78);
            return;
        }
        if (effects) beacons(draw,time,1.06,1.12,CYAN);
        if (age<0 || age>=29) return;
        float height=age<12?96-age*82/12:14*pow2(max(0,16-age)/4);
        if (age>=16 && effects) ring(draw,.8,1+(age-16)*.24,time,.13f,0x99f8daaa);
        pose.translate(0,height+.59,0);
        if (age>22) pose.scale(1,(29-age)/7,1);
        draw.part("drop_pod",0,1,FULL_BRIGHT);
        if (effects && height>0) {
            draw.glow(1,.4f,9,0x69ff6614);
            draw.glow(1,.21f,4,0xeaffd460);
            if (height<=14) draw.glow(-min(4,height),.43f,min(4,height),0xf3aaffff);
        }
    }

    private static float pow2(float value) { return value*value; }

    static void deck(Draw draw,MachineEntity machine,double time,float age,boolean effects) {
        var pose=draw.pose();
        if (machine.role()==Machines.Role.PLANETARY_LOGISTICS_PAD) {
            draw.part("logistics_deck",0);
            if (effects) beacons(draw,time,1.06,.76,machine.mode()==LogisticsMode.SUPPLY?GOLD:CYAN);
            if (age>=0 && age<17) return;
            pose.scale(.78f,.78f,.78f);
            draw.part("cargo_shuttle",1.08+.1*sin(time*.13));
            return;
        }
        draw.part("command_table",0);
        if (!effects) return;
        pose.translate(0,1.86,0);
        draw.yaw(time*.022);
        draw.tilt(.22);
        sphere(draw,0,.21f,GOLD);
        sphere(draw,0,.31f,0x38ffbc32);
        for (int planet=1;planet<=3;planet++) {
            draw.yaw(time*.012/planet+2);
            ring(draw,0,.36*planet,0,.021f,0x9958e8ff);
            pose.pushPose();
            pose.translate(.36*planet,0,0);
            sphere(draw,0,.085f,CYAN);
            draw.glow(.1f,.03f,.18f,GOLD);
            ring(draw,.28,.1,time*.08,.014f,0xffffe69c);
            pose.popPose();
        }
    }
}
