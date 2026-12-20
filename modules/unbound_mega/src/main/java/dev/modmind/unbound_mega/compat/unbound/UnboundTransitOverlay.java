package dev.modmind.unbound_mega.compat.unbound;

import dev.modmind.unbound_mega.client.MegaTerminalUi;
import dev.modmind.unbound_mega.core.travel.LiftRide;
import dev.modmind.unbound_mega.core.travel.TravelNetwork.Transit;
import me.moltea.unbound.client.gui.live.Pen;
import me.moltea.unbound.client.gui.live.Type.Face;
import me.moltea.unbound.client.passage.Channel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import static dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi.*;

public final class UnboundTransitOverlay {
    private static final class Canvas { static final Pen PEN=new Pen(); }

    private static String resolve(String label) {
        if(!label.contains(":") || ResourceLocation.tryParse(label)==null) return label;
        return label.startsWith("unbound_mega:") && !label.endsWith("_domain")?
                MegaTerminalUi.station(label):MegaTerminalUi.body(label);
    }
    public static float opacity(int direction,float ticks) {
        if(ticks<0) return 0;
        return switch(Math.abs(direction)) {
            case 1 -> ticks>LiftRide.DURATION+6?0:Math.clamp((ticks-54)/24,0,1);
            case 2 -> Math.clamp(1-ticks/16,0,1);
            case 3 -> Math.clamp((44-ticks)/14,0,1);
            default -> 0;
        };
    }
    public static void draw(GuiGraphics g,Transit route,float ticks) {
        float fade=opacity(route.direction(),ticks);
        if(fade<=0) return;
        Pen pen=Canvas.PEN;
        int mode=Math.abs(route.direction());
        float progress=mode==2?1:Math.clamp(mode==3?ticks/30:(ticks-54)/(LiftRide.DURATION-54),0,1);
        g.fill(0,0,g.guiWidth(),g.guiHeight(),Math.round(247*fade)<<24|0x111210);
        g.flush();
        var frame=Channel.begin(pen);
        pen.fade(fade);
        float cx=frame.w()/2,cy=frame.h()/2;
        String from=resolve(route.fromLabel()),to=resolve(route.toLabel());
        String headline=(route.direction()==-3?"离泊进入 ":route.direction()<0?"返回 ":"进入 ")+to;
        pen.text("通讯链路 // "+route.channelMode(),Face.TITLE,38,cx-774,cy-152,Pen.Align.LEFT,CREAM);
        pen.slab(cx-774,cy-110,1548,212,0,54,0,54,CYAN);
        float size=Math.min(124,124*1420/Math.max(1,pen.width(headline,Face.DISPLAY,124)));
        pen.text(headline,Face.DISPLAY,size,cx,cy+size*.34f,Pen.Align.CENTER,INK);
        float y=cy+186;
        pen.label(from,Face.STRONG,34,cx-410,y+12,370,Pen.Align.RIGHT,CREAM);
        pen.label(to,Face.STRONG,34,cx+410,y+12,370,Pen.Align.LEFT,CYAN);
        pen.rect(cx-386,y-12,24,24,CREAM);
        pen.rect(cx+362,y-12,24,24,CYAN);
        pen.dashes(new float[]{cx-348,y,cx+348,y},5,26,44,(ticks*3)%44,CYAN);
        pen.rect(cx-357+696*progress,y-9,18,18,CREAM);
        Channel.submit(g,pen,1);
    }
}
