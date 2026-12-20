package dev.modmind.unbound_integration.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.modmind.unbound_integration.GuideModel;
import dev.modmind.unbound_integration.PackJournal;
import dev.modmind.unbound_integration.client.JournalCard;
import dev.modmind.unbound_integration.client.JournalNavigation;
import dev.modmind.unbound_integration.client.JournalRoutes;
import dev.modmind.unbound_integration.client.PackJournalScreen;
import me.moltea.unbound.client.ModSettings;
import me.moltea.unbound.client.Quality;
import me.moltea.unbound.client.gui.*;
import me.moltea.unbound.client.gui.live.Pen;
import me.moltea.unbound.progress.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.*;
import java.util.function.Predicate;

@Mixin(value=JournalScreen.class,remap=false)
abstract class JournalScreenMixin {
    @Shadow private String selected;
    @Shadow private float zoom,cameraX,cameraY,targetX,targetY;
    @Shadow private boolean anchored,panning;
    @Shadow private String aimed;
    @Shadow private Guide.Chapter picked;
    @Shadow private int foundRevision;
    @Shadow private long seekAt;
    @Shadow private static int stripPadNow(Ui.View view) { throw new AssertionError(); }
    @Shadow private static int section(Pen p,String heading,String text,int x,int y,int w,int color) { throw new AssertionError(); }
    @Shadow private static int caption(Pen p,String heading,int x,int y,int w,int color) { throw new AssertionError(); }
    @Unique private final JournalCard integration$card=new JournalCard();
    @Unique private boolean integration$focus;
    @Unique private static final String INTEGRATION_NODES="Lme/moltea/unbound/progress/Guide;NODES:Ljava/util/List;";

    @Redirect(method={"entries","bound","label","progressShort","progressText"},at=@At(value="FIELD",
            target=INTEGRATION_NODES),require=10)
    private static List<GuideNode> integration$staticNodes() { return PackJournalScreen.nodes(); }

    @Redirect(method={"research","goTo","describeSearch","describeMap","chapterInView","nodeAt","drawChapters",
            "drawMap","drawFound","drawChapterNames","planLabels","drawNodeTooltip","mouseReleased"},
            at=@At(value="FIELD",target=INTEGRATION_NODES),require=23)
    private List<GuideNode> integration$nodes() { return PackJournalScreen.nodes(); }

    @Redirect(method={"showNode","chapterShown","goalLine","refresh","drawDetails"},
            at=@At(value="INVOKE",target="Lme/moltea/unbound/progress/Guide;node(Ljava/lang/String;)Lme/moltea/unbound/progress/GuideNode;"),require=6)
    private GuideNode integration$node(String key) {
        return PackJournalScreen.active() ? PackJournal.book().node(key) : Guide.node(key);
    }

    @Redirect(method={"describeSearch","drawChapterNames"},at=@At(value="INVOKE",
            target="Lme/moltea/unbound/progress/Guide$Chapter;values()[Lme/moltea/unbound/progress/Guide$Chapter;"),require=2)
    private Guide.Chapter[] integration$allChapters() {
        return PackJournalScreen.active() ? PackJournal.book().chapters.toArray(Guide.Chapter[]::new) : Guide.Chapter.values();
    }

    @Redirect(method="drawChapters",at=@At(value="INVOKE",
            target="Lme/moltea/unbound/progress/Guide;chapterOf(Ljava/lang/String;)Lme/moltea/unbound/progress/Guide$Chapter;"))
    private Guide.Chapter integration$goalChapter(String key) {
        return PackJournalScreen.active() ? PackJournal.book().node(key).chapter() : Guide.chapterOf(key);
    }

    @ModifyArg(method={"progressShort","progressText"},at=@At(value="INVOKE",
            target="Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"),require=2)
    private static Predicate<GuideNode> integration$completed(Predicate<GuideNode> nativeFilter) {
        return PackJournalScreen.progressFilter(nativeFilter);
    }

    @Inject(method="layout",at=@At("HEAD"),cancellable=true)
    private static void integration$layout(CallbackInfoReturnable<PathLayout> cir) {
        if (PackJournalScreen.active()) cir.setReturnValue(PackJournalScreen.current().map());
    }

    @Inject(method="effectiveState",at=@At("HEAD"),cancellable=true)
    private static void integration$state(GuideNode node,Progress progress,CallbackInfoReturnable<GuideNode.State> cir) {
        if (PackJournalScreen.active()) cir.setReturnValue(JournalCard.state(node.id()));
    }

    @Redirect(method="goalLine",at=@At(value="INVOKE",target="Lme/moltea/unbound/progress/GuideNode;state(Lme/moltea/unbound/progress/Progress;)Lme/moltea/unbound/progress/GuideNode$State;"))
    private GuideNode.State integration$goal(GuideNode n,Progress progress) {
        return PackJournalScreen.active() ? JournalCard.state(n.id()) : n.state(progress);
    }

    @ModifyConstant(method="goalLine",constant=@Constant(stringValue="state.done"))
    private String integration$goalStatus(String done) {
        var screen=PackJournalScreen.current();
        if (screen==null) return done;
        var progress=JournalCard.get(screen.goal());
        return JournalNavigation.fallbackLabel(progress==null ? GuideModel.Status.HIDDEN : progress.status());
    }

    @Inject(method="firstOpen",at=@At("HEAD"),cancellable=true)
    private static void integration$first(Progress p,CallbackInfoReturnable<String> cir) {
        // goalLine, drawChapters, the clickable header and refresh all consult firstOpen.
        if (PackJournalScreen.active()) cir.setReturnValue(PackJournalScreen.current().goal());
    }

    @Inject(method="chapterShown",at=@At("HEAD"),cancellable=true)
    private void integration$selectedChapter(CallbackInfoReturnable<Guide.Chapter> cir) {
        var screen=PackJournalScreen.current();
        if (screen!=null && screen.selectedChapter()!=null) cir.setReturnValue(screen.selectedChapter());
    }

    @Inject(method="select",at=@At("RETURN"))
    private void integration$selection(String key, CallbackInfo ci) {
        if (!PackJournalScreen.active()) return;
        seekAt=-1; // A pending delayed search must not undo an explicit selection.
        PackJournalScreen.current().reveal(key);
        integration$card.clear();
    }

    // 0.18.2 calls the coordinate overload directly on a chapter click and via
    // the string overload for the header and search. Do not change mouseReleased's fling.
    @ModifyArg(method={"mouseClicked","lookAt(Ljava/lang/String;Z)V"},at=@At(value="INVOKE",
            target="Lme/moltea/unbound/client/gui/JournalScreen;lookAt(FFZ)V"),index=2,require=2)
    private boolean integration$snap(boolean snap) {
        return PackJournalScreen.active() || snap;
    }

    @Inject(method="lookAt(FFZ)V",at=@At("RETURN"))
    private void integration$focusRequested(float x,float y,boolean snap,CallbackInfo ci) {
        if (PackJournalScreen.active()) integration$focus=snap;
    }

    @Inject(method="goTo",at=@At("RETURN"))
    private void integration$searchSelection(CallbackInfo ci) {
        // goTo skips select when cycling to an already selected result.
        if (PackJournalScreen.active()) PackJournalScreen.current().reveal(selected);
    }

    @Inject(method="moveCamera",at=@At("RETURN"))
    private void integration$frameSelection(@Coerce Object area,CallbackInfo ci) {
        var screen=PackJournalScreen.current();
        if (screen==null || !integration$focus) return;
        // Native dragging and wheel zoom clear both aim markers. Give control
        // back immediately, including the native bounds and zoom anchor.
        if (panning || anchored || (aimed==null && picked==null)) {
            integration$focus=false;
            return;
        }
        // bound() constrains both current and destination on every frame. Its
        // edge padding can leave a chapter entrance under search or off screen.
        var map=screen.map();
        int i=map.index(selected);
        if (i<0 || JournalCard.get(selected)==null) return;
        int j=map.index(screen.companion(selected));
        if (j<0) j=i;
        var tree=(JournalBox)area;
        cameraX=targetX=JournalNavigation.center(map.x(i),map.x(j),tree.integration$w(),zoom);
        cameraY=targetY=JournalNavigation.center(map.y(i),map.y(j),tree.integration$h(),zoom);
    }

    @Inject(method="draw",at=@At("HEAD"))
    private void integration$refresh(CallbackInfo ci) {
        var screen=PackJournalScreen.current();
        if (screen==null || !screen.refreshSnapshot(selected)) return;
        foundRevision=-1;
        integration$card.clear();
    }

    @Inject(method="visibleChapters",at=@At("HEAD"),cancellable=true)
    private static void integration$chapters(Progress progress,CallbackInfoReturnable<List<Guide.Chapter>> cir) {
        if (PackJournalScreen.active()) cir.setReturnValue(PackJournalScreen.current().chapters());
    }

    @Inject(method="chapterStart",at=@At("HEAD"),cancellable=true)
    private static void integration$entry(Guide.Chapter chapter,CallbackInfoReturnable<String> cir) {
        if (PackJournalScreen.active()) cir.setReturnValue(PackJournalScreen.current().first(chapter));
    }

    @Inject(method="stripPad",at=@At("HEAD"),cancellable=true)
    private static void integration$pad(Ui.View view,CallbackInfoReturnable<Integer> cir) {
        if (PackJournalScreen.active()) cir.setReturnValue(stripPadNow(view));
    }

    // Keep the native button, labels, sound and selection handling local to this book.
    @Unique private static final String INTEGRATION_ALL="Lme/moltea/unbound/client/ModSettings;allChapters:Z";
    @ModifyExpressionValue(method={"draw","drawChapters","drawStripProgress","toggleAllChapters"},
            at=@At(value="FIELD",target=INTEGRATION_ALL,opcode=Opcodes.GETSTATIC))
    private boolean integration$mode(boolean original) {
        return PackJournalScreen.active() ? PackJournalScreen.current().showAllChapters() : original;
    }

    @Redirect(method="toggleAllChapters",at=@At(value="FIELD",target=INTEGRATION_ALL,opcode=Opcodes.PUTSTATIC))
    private void integration$setMode(boolean value) {
        if (PackJournalScreen.active()) PackJournalScreen.current().showAllChapters(value);
        else ModSettings.allChapters=value;
    }

    @Redirect(method="toggleAllChapters",at=@At(value="INVOKE",target="Lme/moltea/unbound/client/ModSettings;save()V"))
    private void integration$saveMode() {
        if (!PackJournalScreen.active()) ModSettings.save();
    }

    @Inject(method="content",at=@At("RETURN"))
    private void integration$measure(CallbackInfoReturnable<?> cir) {
        if (PackJournalScreen.active())
            PackJournalScreen.current().fitChapters(((JournalBox)cir.getReturnValue()).integration$h());
    }

    @Inject(method="chapterTab",at=@At("RETURN"))
    private void integration$hover(Ui.View view,@Coerce Object scene,Guide.Chapter chapter,CallbackInfoReturnable<?> cir) {
        if (!PackJournalScreen.active()) return;
        var box=(JournalBox)cir.getReturnValue();
        PackJournalScreen.current().chapterHover(view.hovers(box.integration$x(),box.integration$y(),
                box.integration$w(),box.integration$h()+3));
    }

    // Layout, painting and hit testing must use the same slice. Navigation sees the complete list.
    @Unique private static final String INTEGRATION_VISIBLE="Lme/moltea/unbound/client/gui/JournalScreen;visibleChapters(Lme/moltea/unbound/progress/Progress;)Ljava/util/List;";
    @ModifyExpressionValue(method={"chapterBox","stripTab","stripWidth"},at=@At(value="INVOKE",target=INTEGRATION_VISIBLE),require=3)
    private static List<Guide.Chapter> integration$layoutRows(List<Guide.Chapter> list) {
        return PackJournalScreen.active() ? PackJournalScreen.current().chapterWindow(list) : list;
    }

    @ModifyExpressionValue(method={"drawChapters","drawStripProgress","mouseClicked"},at=@At(value="INVOKE",target=INTEGRATION_VISIBLE),require=3)
    private List<Guide.Chapter> integration$visibleRows(List<Guide.Chapter> list) {
        return integration$layoutRows(list);
    }

    // Native PathLayout.place() and PathLayout.route() now drive PackJournalScreen directly
    // for compact radial constellation layout and 45-degree diagonal star-chart routes.

    @Inject(method="drawDetails",at=@At("HEAD"))
    private void integration$begin(GuiGraphics g, Ui.View view, @Coerce Object box,float time,CallbackInfo ci) {
        if (PackJournalScreen.active()) integration$card.begin(view,selected);
    }

    @Redirect(method="drawDetails",at=@At(value="INVOKE",target="Lme/moltea/unbound/client/gui/JournalScreen;section(Lme/moltea/unbound/client/gui/live/Pen;Ljava/lang/String;Ljava/lang/String;IIII)I"),require=3)
    private int integration$details(Pen pen,String heading,String text,int x,int y,int width,int color) {
        var p=PackJournalScreen.active() ? JournalCard.get(selected) : null;
        if (p==null) return section(pen,heading,text,x,y,width,color);
        // DONE gets both story and task from Unbound. Avoid duplicating the description.
        if (p.achieved() && color==-6249838) return y;
        y=integration$card.actions(pen,p,x,y,width);
        String label= "个人 · "+
                (p.claimed()?"已领取":p.status()==GuideModel.Status.READY?"待领取":heading);
        y=section(pen,label,JournalCard.objectives(p),x,y,width,color);
        return section(pen,"指引",text,x,y,width,Ui.GOLD);
    }

    @Redirect(method="drawDetails",at=@At(value="INVOKE",target="Lme/moltea/unbound/client/gui/JournalScreen;caption(Lme/moltea/unbound/client/gui/live/Pen;Ljava/lang/String;IIII)I"))
    private int integration$locked(Pen pen,String heading,int x,int y,int width,int color) {
        var p=PackJournalScreen.active() ? JournalCard.get(selected) : null;
        if (p!=null && p.status()==GuideModel.Status.LOCKED) {
            y=integration$card.actions(pen,p,x,y,width);
            y=section(pen,p.node().title(),JournalCard.objectives(p),x,y,width,Ui.CYAN);
            heading=p.node().mode().equals("any")?"任一前置":heading;
        }
        return caption(pen,heading,x,y,width,color);
    }

    @Redirect(method="drawDetails",at=@At(value="INVOKE",target="Lme/moltea/unbound/progress/Progress;has(Ljava/lang/String;)Z"))
    private boolean integration$parent(Progress original,String key) {
        if (!PackJournalScreen.active()) return original.has(key);
        var p=JournalCard.get(key);
        return p!=null && p.achieved();
    }

    @Inject(method="drawRecipe",at=@At("HEAD"),cancellable=true)
    private void integration$noIconRecipe(Ui.View view,@Coerce Object box,net.minecraft.world.item.Item item,
            int x,int y,int width,CallbackInfoReturnable<Integer> cir) {
        if (PackJournalScreen.active()) cir.setReturnValue(y);
    }

    @Inject(method="clickHow",at=@At("HEAD"),cancellable=true)
    private void integration$click(Ui.View mouse,@Coerce Object area,CallbackInfoReturnable<Boolean> cir) {
        if (!PackJournalScreen.active()) return;
        JournalBox box=(JournalBox)area;
        if (mouse.hovers(box.integration$x(),box.integration$y(),box.integration$w(),box.integration$h())
                && integration$card.click(mouse,selected)) cir.setReturnValue(true);
    }

    @Inject(method="draw",at=@At("RETURN"))
    private void integration$sealFullAlpha(GuiGraphics g,int mx,int my,float delta,CallbackInfo ci) {
        if (Quality.consoleBlur()) return;
        var window=Minecraft.getInstance().getWindow();
        g.flush();
        RenderSystem.colorMask(false,false,false,true);
        try {
            g.fill(RenderType.guiOverlay(),0,0,window.getGuiScaledWidth(),window.getGuiScaledHeight(),0xFF000000);
            g.flush();
        } finally {
            RenderSystem.colorMask(true,true,true,true);
        }
    }
}
