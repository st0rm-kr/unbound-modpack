package dev.modmind.unbound_mega.client.render;

import org.joml.Vector4f;

/** Clip-space directions stay unmirrored behind the pilot. Far-plane clipping is
 * deliberately ignored because orbital geometry uses angular distance compression. */
public record Windshield(float x,float y,float dx,float dy,boolean visible) {
    public static Windshield project(Vector4f clip,float width,float height) {
        float cx=width/2,cy=height/2;
        float dx=clip.x*cx,dy=-clip.y*cy;
        float ax=cx-32,ay=cy-36;
        if(clip.w>0 && Math.abs(dx)<=ax*clip.w && Math.abs(dy)<=ay*clip.w)
            return new Windshield(cx+dx/clip.w,cy+dy/clip.w,0,0,true);
        float length=(float)Math.hypot(dx,dy);
        if(length<1e-5f) { dx=0; dy=1; length=1; }
        float factor=Math.max(Math.abs(dx)/ax,Math.abs(dy)/ay);
        return new Windshield(cx+dx/factor,cy+dy/factor,dx/length,dy/length,false);
    }
}
