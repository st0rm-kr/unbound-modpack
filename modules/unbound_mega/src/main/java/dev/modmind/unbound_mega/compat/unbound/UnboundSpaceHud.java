package dev.modmind.unbound_mega.compat.unbound;

import dev.modmind.unbound_mega.client.render.Windshield;
import me.moltea.unbound.client.gui.Ui;
import me.moltea.unbound.client.space.SkyLabels;
import me.moltea.unbound.client.space.SpaceZoom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import static dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.*;

public final class UnboundSpaceHud {
    private record Camera(String world,Matrix4f clip,Vec3 eye) {}
    private static Camera camera;
    public static void clear() { camera=null; }
    public static void capture(String world,Matrix4f modelView,Matrix4f projection,Vec3 eye,double ticks) {
        camera=new Camera(world,new Matrix4f(projection).mul(modelView),eye);
    }
    public static void draw(GuiGraphics g,CompoundTag view,String key,boolean inside) {
        if(SpaceZoom.active()) return;
        var font=Minecraft.getInstance().font;
        int w=g.guiWidth(), h=g.guiHeight();
        String target=view.getString("target");
        String prompt="";
        int color=0xff66e6f2;
        if(!target.isEmpty()) {
            prompt=inside?tr("leave",key):tr("dock",key)+" · "+Component.translatable(
                    net.minecraft.resources.ResourceLocation.parse(target).toLanguageKey("mega")).getString();
        } else if(view.contains("unfinishedTarget")) {
            prompt=tr("build",stage(view.getCompound("unfinishedTarget")));
            color=0xffe8a444;
        }
        if(!prompt.isEmpty()) g.drawString(font,prompt,(w-font.width(prompt))/2,h-62,color,true);
        if(inside || camera==null || !camera.world.equals(view.getString("world"))) return;
        for(var value:view.getList("rings",10)) {
            var t=(CompoundTag)value;
            if(t.getInt("stage")<1) continue;
            var pos=position(t);
            var delta=pos.subtract(camera.eye);
            var clip=camera.clip.transform(new Vector4f(delta.toVector3f(),1));
            if(!clip.isFinite()) continue;
            var p=Windshield.project(clip,w,h);
            if(SkyLabels.occluded(pos) || !SkyLabels.show(SkyLabels.Kind.STATION,pos,p.x(),p.y(),false)) continue;
            int tint=accent(t);
            if(p.visible()) Ui.diamond(g,p.x(),p.y(),5,1,tint);
            else Ui.arrow(g,p.x(),p.y(),p.dx(),p.dy(),tint);
            String label=Component.translatable(t.getString("nameKey")).getString();
            int x=Math.max(2,Math.min(w-font.width(label)-2,(int)p.x()+9)), y=(int)p.y()-6;
            if(!prompt.isEmpty() && Math.abs(y-h+62)<20) y=h-84;
            g.drawString(font,label,x,y,tint,true);
            if(p.visible()) g.drawString(font,Math.round(delta.length())+" m",x,y+10,0xffd0e2ef,true);
        }
    }
}
