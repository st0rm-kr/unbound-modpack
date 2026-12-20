package dev.modmind.unbound_integration.client;

import dev.modmind.unbound_integration.GuideModel.Link;
import dev.modmind.unbound_mega_api.journal.MegaJournalProvider;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.Entry;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.Material;
import me.moltea.unbound.client.Quality;
import me.moltea.unbound.client.gui.Clip;
import me.moltea.unbound.client.gui.JournalFrame;
import me.moltea.unbound.client.gui.JournalFrame.Rect;
import me.moltea.unbound.client.gui.Ui;
import me.moltea.unbound.client.gui.live.Pen;
import me.moltea.unbound.client.gui.live.Pen.Align;
import me.moltea.unbound.client.gui.live.Type.Face;
import me.moltea.unbound.mc.gui.Click;
import me.moltea.unbound.mc.gui.Key;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

import static me.moltea.unbound.client.gui.JournalFrame.*;

/** Optional client view, loaded after the API mod check. No task, player or server actions. */
final class MegaJournalView {
    private static final int PAPER=0xffe9e9de, PRINT=0xff252923, SUB=0xff525b53, TEAL=0xff14665e;
    private static final int GROUP=26, ROW=42;
    private static final String PREFIX="mega.unbound_integration.";
    private final JournalFrame frame=new JournalFrame();
    private final Pen pen=frame.pen();
    private final MegaJournalData data=new MegaJournalData();
    private final long openedAt=Util.getMillis();
    private final Pane directory=new Pane(), details=new Pane();
    private final List<Action> actions=new ArrayList<>();
    private Ui.View view;
    private Pane dragging;
    private String feedback;
    private long feedbackUntil;
    private boolean reveal;
    private record Action(Rect area, Runnable handler) {}

    static boolean present() { return MegaJournalProvider.isPresent(); }
    int completed() { return data.completed(); }
    int total() { return data.entries().size(); }

    private static String tr(String key,Object... args) {
        return Component.translatable(PREFIX+key,args).getString();
    }

    private static String title(Entry e) {
        return Component.translatableWithFallback(e.titleKey(),e.id().getPath().replace('_',' ')).getString();
    }

    private static String category(String id) {
        if (id.isBlank()) return tr("category.other");
        String raw=Component.translatableWithFallback(id,id.replace('_',' ')).getString();
        return Component.translatableWithFallback(PREFIX+"category."+id,raw).getString();
    }

    private static String state(Entry e) {
        if (!e.unlocked()) return tr("locked");
        if (MegaJournalData.complete(e)) return tr("complete");
        if (e.totalStages()==0) return tr("no_stages");
        if (e.currentStage()==0) return tr("ready");
        return tr("building",e.currentStage()+1);
    }

    private static String itemName(Material material) {
        String id=material.item().toString();
        return GuideText.item(id,id);
    }

    void draw(GuiGraphics g,int mouseX,int mouseY) {
        if (data.update(MegaJournalData.read())) {
            directory.offset=details.offset=0;
            dragging=null;
        }
        actions.clear();
        view=Ui.begin(g,mouseX,mouseY);
        try {
            frame.begin(view);
            float time=Quality.consoleMotion() ? (Util.getMillis()-openedAt)/1000f : 0;
            frame.background(g,1,0,0,time);
            String note=Util.getMillis()<feedbackUntil ? feedback : tr("hint");
            Rect body=frame.header(JournalFrame.panel(view),Tab.MANUAL,new Line(GOLD,tr("shared"),note,false));
            int rail=Math.clamp(body.w()/3,120,264);
            Rect left=new Rect(body.x(),body.y(),rail,body.h());
            Rect card=new Rect(left.right()+8,body.y(),body.w()-rail-8,body.h());
            panel(left,0xee171a17);
            panel(card,PAPER);
            pen.rect(left.x(),left.y(),left.w(),2,GOLD);
            label(tr("directory"),Face.TITLE,15,left.x()+12,left.y()+23,rail-24,GOLD);
            directory.box=new Rect(left.x(),left.y()+32,rail,left.h()-36);
            if (data.selected()==null) {
                label(tr("empty_short"),Face.TEXT,13,left.x()+12,left.y()+54,rail-24,MUTE);
                int width=card.w()-36;
                List<String> lines=pen.wrap(tr("empty"),Face.TEXT,14,width);
                int top=card.y()+Math.max(8,(card.h()-44-lines.size()*19)/2);
                pen.rect(card.x()+18,top,28,3,TEAL);
                label(tr("empty_title"),Face.TITLE,19,card.x()+18,top+28,width,PRINT);
                for (int i=0;i<lines.size();i++)
                    label(lines.get(i),Face.TEXT,14,card.x()+18,top+53+i*19,width,SUB);
                frame.flush(g,false);
            } else {
                drawHeading(card,data.selected());
                frame.flush(g,false);
                clipped(g,directory,this::drawDirectory);
                clipped(g,details,() -> drawDetails(data.selected()));
            }
            frame.drawTip(g);
        } finally {
            Ui.end(g);
        }
    }

    private void panel(Rect r,int color) { pen.rect(r.x(),r.y(),r.w(),r.h(),color); }

    private void label(String text,Face face,int size,int x,int y,int width,int color) {
        if (width>0) pen.label(text,face,size,x,y,width,Align.LEFT,color);
    }

    private void clipped(GuiGraphics g,Pane pane,Runnable paint) {
        Rect b=pane.box;
        boolean visible=Clip.push(g,b.x(),b.y(),b.right(),b.bottom());
        try {
            if (visible) paint.run();
            frame.flush(g,true);
        } finally {
            Clip.pop(g);
        }
    }

    private void drawDirectory() {
        Rect b=directory.box;
        int height=0, selectedY=0;
        String group=null;
        for (Entry entry:data.entries()) {
            if (!entry.category().equals(group)) { group=entry.category(); height+=GROUP; }
            if (entry==data.selected()) selectedY=height;
            height+=ROW;
        }
        directory.resize(height);
        if (reveal) {
            directory.moveTo(Math.clamp(directory.offset,selectedY+Math.min(0,ROW-b.h()),selectedY));
            reveal=false;
        }
        int y=b.y()-directory.offset;
        group=null;
        for (Entry e:data.entries()) {
            if (!e.category().equals(group)) {
                group=e.category();
                if (y+GROUP>b.y() && y<b.bottom()) {
                    label(category(group),Face.STRONG,13,b.x()+12,y+18,b.w()-24,MUTE);
                }
                y+=GROUP;
            }
            if (y>=b.bottom()) break;
            if (y+ROW>b.y()) {
                Rect row=new Rect(b.x()+5,y,b.w()-16,ROW-3);
                boolean selected=e==data.selected();
                boolean hover=button(row,b,() -> select(e));
                panel(row,selected ? 0xff34433e : hover ? PLATE_2 : PLATE);
                if (selected) pen.rect(row.x(),row.y(),3,row.h(),GOLD);
                frame.item(GuideText.stack(e.icon().toString()),row.x()+8,y+9,21);
                label(title(e),Face.STRONG,14,row.x()+35,y+16,row.w()-40,selected ? GOLD : BONE);
                label(state(e),Face.TEXT,12,row.x()+35,y+32,row.w()-40,e.unlocked() ? Ui.CYAN : MUTE);
                if (hover) frame.tip(title(e),List.of(category(group),state(e)),GOLD);
            }
            y+=ROW;
        }
        JournalFrame.scrollbar(pen,b,directory.offset,directory.limit,GOLD);
    }

    private void drawHeading(Rect card,Entry e) {
        int x=card.x()+14, y=card.y(), width=card.w()-28;
        boolean pinned=e.id().equals(GuideClient.trackedWonder);
        boolean pinnable=!MegaJournalData.complete(e) && e.missing().stream().anyMatch(m -> m.count()>0);
        int room=width;
        if (pinned || pinnable) {
            String text=tr(pinned ? "untrack" : "track");
            int w=Math.min(width/2,Math.round(pen.width(text,Face.STRONG,13))+22);
            Rect toggle=new Rect(x+width-w,y+12,w,25);
            boolean hover=button(toggle,card,() -> GuideClient.trackedWonder=pinned ? null : e.id());
            panel(toggle,hover ? PLATE_2 : PLATE);
            pen.rect(toggle.x(),toggle.y(),3,25,pinned ? GOLD : Ui.CYAN);
            label(text,Face.STRONG,13,toggle.x()+10,y+29,w-14,hover || pinned ? GOLD : BONE);
            room-=w+8;
        }
        label(title(e),Face.TITLE,19,x,y+28,room,PRINT);
        String status=state(e);
        if (e.totalStages()>0) status+="   "+tr("stages",e.currentStage(),e.totalStages());
        label(status,Face.STRONG,13,x,y+50,width,TEAL);
        pen.rect(x,y+57,width,3,0xffc9cec3);
        if (e.totalStages()>0 && e.currentStage()>0)
            pen.rect(x,y+57,width*((float)e.currentStage()/e.totalStages()),3,TEAL);
        details.box=new Rect(card.x(),y+65,card.w(),card.h()-70);
    }

    private int heading(String text,int x,int y,int width) {
        pen.rect(x,y+7,3,13,TEAL);
        label(text,Face.TITLE,14,x+9,y+19,width-9,TEAL);
        return y+25;
    }

    private int paragraph(String text,int x,int y,int width,int color) {
        for (String line:pen.wrap(text,Face.TEXT,14,width)) {
            label(line,Face.TEXT,14,x,y+14,width,color);
            y+=19;
        }
        return y+5;
    }

    private int section(String name,String key,int x,int y,int width) {
        String text=Component.translatableWithFallback(key,tr("no_text")).getString();
        return paragraph(text,x,heading(tr(name),x,y,width),width,PRINT);
    }

    private void drawDetails(Entry e) {
        Rect b=details.box;
        int x=b.x()+14, y=b.y()-details.offset, width=b.w()-30;
        y=section("summary",e.summaryKey(),x,y,width);
        y=section("access",e.accessKey(),x,y,width);
        y=section("mechanics",e.mechanicsKey(),x,y,width);
        y=heading(tr("missing"),x,y,width);
        List<Material> missing=MegaJournalData.missing(e);
        if (missing.isEmpty()) y=paragraph(tr("no_materials"),x,y,width,SUB);
        boolean jei=ModList.get().isLoaded("jei");
        for (Material material:missing) {
            if (y+27>b.y() && y<b.bottom()) drawMaterial(material,new Rect(x,y,width,26),jei);
            y+=29;
        }
        y=heading(tr("top"),x,y+4,width);
        if (e.contributors().isEmpty()) y=paragraph(tr("no_contributors"),x,y,width,SUB);
        int rank=0;
        for (var contribution:MegaJournalData.top(e)) {
            String points=String.valueOf(contribution.score());
            int valueWidth=Math.min(width/2,(int)Math.ceil(pen.width(points,Face.STRONG,13))+3);
            if (rank%2==0) pen.rect(x,y,width,23,0xffdfe2d8);
            label("0"+(++rank),Face.STRONG,13,x+5,y+16,22,TEAL);
            label(contribution.name(),Face.TEXT,14,x+30,y+16,width-valueWidth-40,PRINT);
            pen.label(points,Face.STRONG,13,x+width-5-valueWidth,y+16,valueWidth,Align.RIGHT,TEAL);
            if (b.contains(view.mouseX(),view.mouseY()) && view.hovers(x,y,width,23))
                frame.tip(contribution.name(),List.of(points),GOLD);
            y+=23;
        }
        details.resize(y+8-b.y()+details.offset);
        JournalFrame.scrollbar(pen,b,details.offset,details.limit,TEAL);
    }

    private void drawMaterial(Material material,Rect row,boolean jei) {
        String id=material.item().toString();
        var icon=GuideText.stack(id);
        boolean enabled=jei && !icon.isEmpty();
        boolean hover=button(row,details.box,enabled ? () -> recipe(id) : null);
        panel(row,hover && enabled ? 0xffc7dcd2 : 0xffdfe2d8);
        frame.item(icon,row.x()+5,row.y()+4,18);
        int right=row.right()-6;
        if (enabled) {
            String text=tr("recipe");
            int w=(int)Math.ceil(pen.width(text,Face.STRONG,12))+10;
            if (row.w()<290) { text="JEI"; w=30; }
            label(text,Face.STRONG,12,right-w+5,row.y()+18,w-5,TEAL);
            right-=w+5;
        }
        String count="× "+material.count();
        int valueWidth=Math.min((right-row.x()-30)*2/3,(int)Math.ceil(pen.width(count,Face.STRONG,13))+2);
        String name=itemName(material);
        label(name,Face.TEXT,14,row.x()+28,row.y()+18,right-row.x()-36-valueWidth,PRINT);
        pen.label(count,Face.STRONG,13,right-valueWidth,row.y()+18,valueWidth,Align.RIGHT,PRINT);
        if (hover) frame.tip(name,List.of(count,enabled ? tr("recipe") : tr("no_recipe")),GOLD);
    }

    private void recipe(String id) {
        GuideLinks.open(new Link("jei",id),Minecraft.getInstance().screen,msg -> {
            feedback=msg;
            feedbackUntil=Util.getMillis()+4500;
        });
    }

    // Intersect hit areas with the exact clip used to paint them, including the first/last partial row.
    private boolean button(Rect row,Rect clip,Runnable action) {
        int top=Math.max(row.y(),clip.y()), bottom=Math.min(row.bottom(),clip.bottom());
        if (bottom<=top) return false;
        Rect hit=new Rect(row.x(),top,row.w(),bottom-top);
        if (action!=null) actions.add(new Action(hit,action));
        return hit.contains(view.mouseX(),view.mouseY());
    }

    private void select(Entry entry) {
        if (entry!=data.selected()) {
            data.select(entry);
            details.offset=0;
            feedbackUntil=0;
            actions.clear();
        }
    }

    void click(PackJournalScreen screen,Click click) {
        if (click.button()!=0 || view==null) return;
        Ui.View mouse=Ui.view(click.x(),click.y());
        int x=mouse.mouseX(), y=mouse.mouseY();
        if (frame.click(screen,screen,x,y,screen::show) || data.selected()==null) return;
        for (Pane pane:List.of(directory,details)) {
            if (pane.limit>0 && pane.box.contains(x,y) && x>=pane.box.right()-10) {
                dragging=pane;
                drag(click);
                return;
            }
        }
        for (Action action:actions) if (action.area.contains(x,y)) {
            action.handler.run();
            return;
        }
    }

    void release() { dragging=null; }

    void drag(Click click) {
        if (dragging==null) return;
        int y=Ui.view(click.x(),click.y()).mouseY();
        Rect b=dragging.box;
        int track=b.h()-16;
        float thumb=Math.max(20f,track*(float)b.h()/(b.h()+dragging.limit));
        float ratio=(y-b.y()-8-thumb/2)/Math.max(1f,track-thumb);
        dragging.moveTo(Math.round(ratio*dragging.limit));
        actions.clear();
    }

    void scroll(Ui.View mouse,double dy) {
        if (data.selected()==null || dy==0) return;
        for (Pane pane:List.of(directory,details)) {
            if (pane.box.contains(mouse.mouseX(),mouse.mouseY())) {
                pane.moveTo(pane.offset-(int)Math.round(dy*36));
                actions.clear();
                return;
            }
        }
    }

    void key(Key key) {
        if (data.selected()==null) return;
        if (key.isUp() || key.isDown()) {
            int i=data.entries().indexOf(data.selected())+(key.isUp() ? -1 : 1);
            select(data.entries().get(Math.clamp(i,0,total()-1)));
            reveal=true;
        } else {
            int step=Math.max(20,details.box.h()-22);
            switch (key.key()) {
                case GLFW.GLFW_KEY_PAGE_UP -> details.moveTo(details.offset-step);
                case GLFW.GLFW_KEY_PAGE_DOWN -> details.moveTo(details.offset+step);
                case GLFW.GLFW_KEY_HOME -> details.moveTo(0);
                case GLFW.GLFW_KEY_END -> details.moveTo(details.limit);
                default -> { return; }
            }
            actions.clear();
        }
    }

    private static final class Pane {
        Rect box;
        int offset, limit;
        void resize(int height) {
            limit=Math.max(0,height-box.h());
            moveTo(offset);
        }
        void moveTo(int value) { offset=Math.clamp(value,0,limit); }
    }

    /** A pin follows the project id, so a stage change replaces the material list automatically. */
    static void hud(GuiGraphics g,int y) {
        Entry entry=MegaJournalData.read().entries().stream()
                .filter(e -> e.id().equals(GuideClient.trackedWonder)).findFirst().orElse(null);
        if (entry==null || MegaJournalData.complete(entry)) {
            GuideClient.trackedWonder=null;
            return;
        }
        List<Material> materials=MegaJournalData.missing(entry);
        int rows=Math.clamp((g.guiHeight()-y-35)/13,1,3);
        int pages=Math.max(1,Math.ceilDiv(materials.size(),rows));
        int page=(int)((Util.getMillis()/4000)%pages);
        int first=page*rows, n=Math.min(rows,materials.size()-first);
        int width=Math.min(218,g.guiWidth()-12), height=24+13*Math.max(1,n);
        GuidePaint.panel(g,new GuideLayout.Box(6,y,width,height),0xe3071422,GuidePaint.EDGE);
        g.fill(6,y,8,y+height,GOLD);
        String position=pages>1 ? "  "+(page+1)+"/"+pages : "";
        GuidePaint.label(g,tr("missing")+position+" · "+title(entry),13,y+6,width-14,GOLD);
        if (n==0) GuidePaint.label(g,tr("no_materials"),13,y+19,width-14,GuidePaint.MUTED);
        for (int i=0;i<n;i++) {
            Material mat=materials.get(first+i);
            int line=y+19+13*i;
            String count="× "+mat.count();
            int w=GuidePaint.font().width(count);
            GuidePaint.label(g,itemName(mat),13,line,width-w-20,GuidePaint.WHITE);
            GuidePaint.label(g,count,6+width-w-7,line,w,GuidePaint.CYAN);
        }
    }
}
