package dev.modmind.unbound_mega.compat.unbound;

import me.moltea.unbound.client.gui.live.*;
import me.moltea.unbound.client.gui.live.Type.Face;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.function.IntConsumer;

public final class UnboundLiveUi {
    public static final int ORANGE=0xFFFF631C, CREAM=0xFFEFE9D8, CYAN=0xFF5CE0E8,
            DIM=0xFFA09E92, CELL=0xFF222320, INK=0xFF111210;
    private final LiveScene scene=new LiveScene();
    private final Pen pen=scene.pen;
    private final LiveColumn column=new LiveColumn();
    private final long opened=Util.getMillis();
    private float scale,ox,oy;
    private long now;
    public double time;
    public void measure(Screen screen,int mx,int my) {
        now=Util.getMillis();
        time=now/1000.0;
        scene.frame(screen,mx,my,now);
        var stage=scene.stage();
        float guiScale=(float)Minecraft.getInstance().getWindow().getGuiScale();
        scale=stage.point()/guiScale;
        ox=stage.x()/guiScale;
        oy=stage.y()/guiScale;
        // Even the smallest console preference must leave room for vanilla item sprites.
        if(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> && scale<.19f) {
            scale=Math.min(screen.width/1920f,screen.height/1080f);
            ox=(screen.width-1920*scale)/2;
            oy=(screen.height-1080*scale)/2;
            scene.mx=sx(mx);
            scene.my=sy(my);
            pen.frame(ox*guiScale,oy*guiScale,scale*guiScale,now,true,scene.mx,scene.my);
        }
    }
    public int x(float v) { return Math.round(ox+scale*v); }
    public int y(float v) { return Math.round(oy+scale*v); }
    public float sx(double x) { return (float)((x-ox)/scale); }
    public float sy(double y) { return (float)((y-oy)/scale); }
    public float scale() { return scale; }
    public void begin(Screen screen,GuiGraphics g,int mx,int my) {
        measure(screen,mx,my);
        float fade=LiveScene.opening(now,opened);
        g.fill(0,0,screen.width,screen.height,LiveScene.scrim(fade));
        g.flush();
        pen.fade(fade);
    }
    public void finish(GuiGraphics g) { pen.submit(g); }
    public void close() { scene.close(); }
    public void header(String title,String role,String code,String word,String detail,boolean active) {
        scene.slab(title,role,code,ORANGE,CREAM,LiveScene.RIGHT);
        scene.state(word,detail,active?CYAN:ORANGE,active,now,LiveScene.RIGHT);
    }
    public void gauge(String label,String value,String unit,double ratio,int color,float x,float y,float w) {
        scene.gauge(label,value,unit,(float)Math.clamp(ratio,0,1),color,false,x,y,w);
    }
    public void call(String title,String detail,float x,float y,float width,float tx,float ty) {
        scene.call(title,detail,x,y,width,new float[]{tx,ty});
    }
    public void tabs(String[] names,int selected,float x,float y,IntConsumer action) {
        scene.tabs(names,selected,x,y,54,action);
    }
    public void systemTabs(java.util.List<String> names,int selected,float x,float y,float width,IntConsumer action) {
        float available=width-8*(names.size()-1);
        float total=0;
        for(String s:names) total+=pen.width(s,Face.TITLE,28)+32;
        float scale=Math.min(1,available/total);
        for(int i=0;i<names.size();i++) {
            int index=i;
            String s=names.get(i);
            float w=(pen.width(s,Face.TITLE,28)+32)*scale;
            boolean active=i==selected;
            boolean hot=over(x,y,w,54);
            box(x,y,w,54,active?ORANGE:hot?CREAM:CELL);
            pen.text(s,Face.TITLE,28*scale,x+w/2,y+27+10*scale,Pen.Align.CENTER,active||hot?INK:CREAM);
            hit(x,y,w,54,()->action.accept(index));
            x+=w+8;
        }
    }
    public boolean click(double x,double y,int button) {
        return button==0 && scene.click(sx(x),sy(y));
    }
    public void hit(float x,float y,float w,float h,Runnable action) { scene.zone(x,y,w,h,action); }
    public boolean over(float x,float y,float w,float h) { return scene.over(x,y,w,h); }
    public void box(float x,float y,float w,float h,int tint) { pen.rect(x,y,w,h,tint); }
    public void line(float x,float y,float a,float b,int tint) { pen.line(x,y,a,b,1/pen.point(),tint); }
    public void path(int color,float... points) { pen.polyline(points,2,color); }
    public void disc(float x,float y,float radius,int color) {
        float[] points=new float[48];
        for(int i=0;i<48;i+=2) {
            points[i]=x+radius*(float)Math.cos(i*Math.PI/24);
            points[i+1]=y+radius*(float)Math.sin(i*Math.PI/24);
        }
        pen.poly(color,points);
    }
    public static String number(long n) { return LiveNumbers.group(n); }
    public void text(String s,float x,float y,float w,int color) { label(s,Face.TEXT,26,x,y,w,color); }
    public void bold(String s,float x,float y,float w,int color) { label(s,Face.TITLE,32,x,y,w,color); }
    private void label(String s,Face face,float size,float x,float y,float w,int color) {
        if(s.isBlank() || w<=0) return;
        size=Math.min(size,size*w/Math.max(1,pen.width(s,face,size)));
        pen.text(s,face,size,x,y+size,Pen.Align.LEFT,color);
    }
    public void button(String s,float x,float y,float w,float h,boolean primary,Runnable action) {
        boolean hot=over(x,y,w,h);
        box(x,y,w,h,hot?CREAM:primary?ORANGE:CELL);
        float size=Math.min(30,30*(w-24)/Math.max(1,pen.width(s,Face.TITLE,30)));
        pen.text(s,Face.TITLE,size,x+w/2,y+h/2+size*.35f,Pen.Align.CENTER,hot||primary?INK:CREAM);
        hit(x,y,w,h,action);
    }
    public void badge(float right,float top) {
        box(right-144,top,144,44,ORANGE);
        box(right-130,top+15,14,14,INK);
        bold("已绑定",right-106,top+5,96,INK);
    }
    public void details(float x,float y,float w,float h) { column.begin(pen,x,y,w,h,(stack,l,t,size)->{}); }
    public void heading(String s) { column.heading(s,CYAN); }
    public void paragraph(String s) { column.paragraph(s,Face.TEXT,26,CREAM,8); }
    public void meter(double value,String s) { column.bar((float)Math.clamp(value,0,1),s,ORANGE); }
    public void end() { column.end(); }
    public void scroll(int step) { column.scroll(step); }
    public void reset() { column.top(); }
}
