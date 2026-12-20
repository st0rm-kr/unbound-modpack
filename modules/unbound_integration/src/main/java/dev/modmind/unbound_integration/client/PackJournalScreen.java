package dev.modmind.unbound_integration.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.modmind.unbound_integration.ClientGuide;
import dev.modmind.unbound_integration.GuideModel;
import dev.modmind.unbound_integration.PackJournal;
import me.moltea.unbound.client.gui.*;
import me.moltea.unbound.mc.gui.Click;
import me.moltea.unbound.mc.gui.Key;
import me.moltea.unbound.mc.gui.Typed;
import me.moltea.unbound.progress.Guide;
import me.moltea.unbound.progress.GuideNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Only synchronous calls on this screen enter the alternate catalogue. No mode survives a
 * callback, a switch to JEI, an exception or closing the book. Only the server owns progress. */
public final class PackJournalScreen extends JournalScreen {
    private static final ThreadLocal<PackJournalScreen> CURRENT = new ThreadLocal<>();
    public static PackJournalScreen current() { return CURRENT.get(); }
    public static boolean active() { return current()!=null; }
    public static boolean megaAvailable() {
        return active() && MegaJournalAccess.available();
    }
    public static boolean megaActive() { return active() && current().viewingMega; }
    public int wondersCompleted() { return mega.completed(); }
    public int wondersTotal() { return mega.total(); }
    public static List<GuideNode> nodes() { return active() ? PackJournal.book().nodes : Guide.NODES; }
    public static Predicate<GuideNode> progressFilter(Predicate<GuideNode> nativeFilter) {
        return active() ? node -> JournalCard.state(node.id())==GuideNode.State.DONE : nativeFilter;
    }

    private boolean showAllChapters = false;
    private int offset, rows = 1;
    private double wheel;
    private boolean overChapters;
    private List<Guide.Chapter> progressive;
    private PathLayout map;
    private Language language;
    private float fontScale;
    private GuideModel.Snapshot last;
    private JournalNavigation navigation;
    private Guide.Chapter selectedChapter;
    public List<?> searchIndex;
    public boolean hiddenHit, panned;
    public float mapZoom = 1;
    private boolean notified;
    private MegaJournalView mega;
    private boolean viewingMega, consumeRelease;

    private <T> T within(Supplier<T> call) {
        var before = CURRENT.get();
        CURRENT.set(this);
        try { return call.get(); }
        finally { if (before==null) CURRENT.remove(); else CURRENT.set(before); }
    }

    public boolean showAllChapters() { return showAllChapters; }
    public void showAllChapters(boolean value) {
        showAllChapters=value;
        offset=0;
        wheel=0;
        revealSelection();
    }

    public List<Guide.Chapter> chapters() {
        var all=PackJournal.book().chapters;
        if (showAllChapters) return all;
        if (progressive==null) progressive=navigation==null ? List.of(all.getFirst())
                : navigation.visibleChapters(all,Guide.Chapter::id,false);
        return progressive;
    }

    public void fitChapters(int height) {
        int capacity=Math.max(1,(height-24)/21);
        if (rows!=capacity) {
            rows=capacity;
            revealSelection();
        }
    }

    public void chapterHover(boolean hovered) { overChapters |= hovered; }

    public List<Guide.Chapter> chapterWindow(List<Guide.Chapter> list) {
        offset=JournalNavigation.offset(offset,list.size(),rows);
        return list.subList(offset,Math.min(list.size(),offset+rows));
    }

    public void reveal(String key) {
        var node=PackJournal.book().node(key);
        selectedChapter=node==null ? null : node.chapter();
        revealSelection();
    }

    private void revealSelection() {
        if (selectedChapter==null) return;
        int index=chapters().indexOf(selectedChapter);
        if (index>=0) offset=Math.clamp(offset,Math.max(0,index-rows+1),index);
    }

    public Guide.Chapter selectedChapter() { return selectedChapter; }

    public PathLayout map() {
        var strings=Language.getInstance();
        float scale=Ui.scaleOf("一",1);
        if (map==null || language!=strings || scale!=fontScale) {
            map=PathLayout.of(JournalScreen.entries());
            language=strings;
            fontScale=scale;
            searchIndex=null;
        }
        return map;
    }

    public String first(Guide.Chapter chapter) {
        return navigation==null ? null : navigation.goal(chapter.id());
    }

    public String goal() {
        if (navigation==null) return PackJournal.ENTRY;
        String key=selectedChapter==null ? null : first(selectedChapter);
        return key==null ? navigation.opening() : key;
    }

    public String companion(String key) {
        if (navigation==null || selectedChapter==null) return key;
        String entry=navigation.entry(selectedChapter.id());
        return key.equals(entry) ? goal() : entry;
    }

    public boolean refreshSnapshot(String selected) {
        if (viewingMega) return false;
        var snapshot=ClientGuide.current().orElse(null);
        if (snapshot==null || snapshot==last) return false;
        if (!notified) notified=snapshot.opened() ? ClientGuide.refresh() : ClientGuide.opened();
        boolean initial=last==null;
        last=snapshot;
        progressive=null;
        navigation=new JournalNavigation(snapshot,key -> PackJournal.book().node(key)!=null);
        searchIndex=null;
        // A late first snapshot can replace the temporary welcome selection with a
        // tracked node. Subsequent progress/claim updates must not take over browsing.
        if (initial || JournalCard.get(selected)==null) showNode(navigation.opening());
        return true;
    }

    @Override public Component getTitle() { return Component.translatable("item.unbound_integration.unbound_journal"); }
    @Override public void draw(GuiGraphics g,int x,int y,float delta) {
        within(() -> {
            if (viewingMega && !megaAvailable()) viewingMega=false;
            if (viewingMega) {
                mega.draw(g,x,y);
                var window=net.minecraft.client.Minecraft.getInstance().getWindow();
                g.flush();
                RenderSystem.colorMask(false,false,false,true);
                try {
                    g.fill(RenderType.guiOverlay(),0,0,window.getGuiScaledWidth(),window.getGuiScaledHeight(),0xFF000000);
                    g.flush();
                } finally {
                    RenderSystem.colorMask(true,true,true,true);
                }
            } else {
                overChapters=false;
                super.draw(g,x,y,delta);
            }
            return null;
        });
    }
    @Override public void show(JournalFrame.Tab tab) {
        within(() -> {
            // The native screen stays on PATH, retaining selection, search, camera and drawer.
            if (tab==JournalFrame.Tab.MANUAL && megaAvailable()) {
                if (mega==null) mega=new MegaJournalView();
                viewingMega=true;
            } else if (viewingMega) {
                viewingMega=false;
            } else super.show(JournalFrame.Tab.PATH);
            return null;
        });
    }
    @Override public void showNode(String id) {
        if (!viewingMega && JournalCard.get(id)!=null) within(() -> { super.showNode(id); return null; });
    }
    @Override public void showChapter(Guide.Chapter ch) {
        if (!viewingMega && PackJournal.book().chapters.contains(ch) && first(ch)!=null)
            within(() -> { super.showChapter(ch); return null; });
    }
    @Override public boolean mouseClicked(Click c,boolean twice) {
        return within(() -> {
            consumeRelease=viewingMega;
            if (!viewingMega) return super.mouseClicked(c,twice);
            mega.click(this,c);
            return true;
        });
    }
    @Override public boolean mouseReleased(Click c) {
        return within(() -> {
            if (!viewingMega && !consumeRelease) return super.mouseReleased(c);
            consumeRelease=false;
            mega.release();
            return true;
        });
    }
    @Override public boolean mouseDragged(Click c,double dx,double dy) {
        return within(() -> {
            if (viewingMega) mega.drag(c);
            return viewingMega || consumeRelease || super.mouseDragged(c,dx,dy);
        });
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        return within(() -> {
            if (!viewingMega) {
                if (!overChapters || chapters().size()<=rows) return super.mouseScrolled(x,y,dx,dy);
                wheel-=dy;
                int steps=(int)wheel;
                wheel-=steps;
                offset=JournalNavigation.offset(offset+steps,chapters().size(),rows);
                return true;
            }
            mega.scroll(Ui.view(x,y),dy);
            return true;
        });
    }
    @Override public boolean keyPressed(Key k) {
        return within(() -> {
            if (!viewingMega) return super.keyPressed(k);
            if (k.isEscape()) onClose();
            else mega.key(k);
            return true;
        });
    }
    @Override public boolean keyReleased(Key k) { return within(() -> viewingMega || super.keyReleased(k)); }
    @Override public boolean charTyped(Typed c) { return within(() -> viewingMega || super.charTyped(c)); }
    @Override public void search(String q) { if (!viewingMega) within(() -> { super.search(q); return null; }); }
    @Override public void searchStep(int i) { if (!viewingMega) within(() -> { super.searchStep(i); return null; }); }
    @Override public void searchFocus() { if (!viewingMega) within(() -> { super.searchFocus(); return null; }); }
    @Override public String describeSearch() { return within(super::describeSearch); }
    @Override public String describeMap() { return within(super::describeMap); }
    @Override public float[] spotOf(String type,String id) { return within(() -> super.spotOf(type,id)); }
    @Override public void lay(boolean full,boolean drawer) { within(() -> { super.lay(full,drawer); return null; }); }
}
