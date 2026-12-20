package dev.modmind.unbound_integration.client;

import dev.modmind.unbound_integration.GuideModel.Progress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import static dev.modmind.unbound_integration.client.GuideLayout.Box;

final class GuidePaint {
    static final int GOLD = 0xfff6cb75, CYAN = 0xff60efe6, WHITE = 0xffecf2f7,
        MUTED = 0xffa7bbd1, LOCK = 0xff8591a7, EDGE = 0xff374966, INK = 0xff081121;
    private GuidePaint() {}

    static int tint(Progress p) {
        return switch (p.status()) {
            case READY, COMPLETE -> GOLD;
            case ACTIVE -> CYAN;
            default -> LOCK;
        };
    }

    static Font font() { return Minecraft.getInstance().font; }
    static String fit(String text, int width) {
        return font().width(text) <= width ? text : font().plainSubstrByWidth(text,Math.max(0,width-font().width("…"))) + "…";
    }
    static void label(GuiGraphics g, String text, int x, int y, int width, int color) {
        if (width >= 7) g.drawString(font(),fit(text,width),x,y,color,false);
    }
    static void center(GuiGraphics g, String text, int x, int y, int width, int color) {
        String value = fit(text,width);
        g.drawString(font(),value,x-font().width(value)/2,y-4,color,false);
    }
    static void fill(GuiGraphics g, Box b, int color) { g.fill(b.x(),b.y(),b.right(),b.bottom(),color); }
    static void panel(GuiGraphics g, Box b, int color, int border) {
        fill(g,b,color);
        g.renderOutline(b.x(),b.y(),b.w(),b.h(),border);
    }
    static void bar(GuiGraphics g, Box b, double value, int color) {
        fill(g,b,0xff24374c);
        if (value > 0) g.fill(b.x(),b.y(),b.x()+Math.max(1,(int)Math.round(b.w()*Math.min(1,value))),b.bottom(),color);
    }
}
