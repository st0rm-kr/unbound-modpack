package dev.modmind.unbound_integration.client;

import dev.modmind.unbound_integration.ClientGuide;
import dev.modmind.unbound_integration.GuideModel.*;
import dev.modmind.unbound_integration.PackJournal;
import me.moltea.unbound.client.gui.Ui;
import me.moltea.unbound.client.gui.live.Pen;
import me.moltea.unbound.client.gui.live.Type;
import me.moltea.unbound.progress.GuideNode.State;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Only actions within the native drawer. The native section renderer owns wrapping, clipping and scrolling. */
public final class JournalCard {
    private record Button(int x, int y, int w, String text, Runnable action) {}
    private final List<Button> buttons = new ArrayList<>();
    private Snapshot drawn;
    private String id;
    private Ui.View view;
    private static Snapshot last;
    private static final Map<String,Progress> byKey = new HashMap<>();

    public static Progress get(String key) {
        if (!PackJournal.owns(key)) return null;
        var now = ClientGuide.current().orElse(null);
        if (now != last) {
            last = now;
            byKey.clear();
            if (now!=null) for (var p : now.nodes()) if (p.status()!=Status.HIDDEN)
                byKey.put(PackJournal.PREFIX+p.node().id(),p);
        }
        return byKey.get(key);
    }

    public static State state(String key) {
        var p = get(key);
        if (p==null) return State.HIDDEN;
        return switch (p.status()) {
            case HIDDEN -> State.HIDDEN;
            case LOCKED -> State.LOCKED;
            case ACTIVE -> State.AVAILABLE;
            case READY, COMPLETE -> State.DONE;
        };
    }

    public void clear() { buttons.clear(); id=null; drawn=null; }

    public void begin(Ui.View view, String key) {
        clear();
        this.view = view;
        if (get(key)==null) return;
        drawn=last;
        id=key;
    }

    public boolean click(Ui.View mouse, String selected) {
        if (!Objects.equals(selected,id) || drawn==null || drawn!=ClientGuide.current().orElse(null)) return false;
        for (Button b : buttons) if (mouse.hovers(b.x,b.y,b.w,22)) {
            b.action.run();
            clear();
            return true;
        }
        return false;
    }

    public int actions(Pen pen, Progress p, int x,int y,int w) {
        if (drawn==null || get(id)!=p) return y;
        Node n=p.node();
        boolean tracked=n.id().equals(drawn.tracked());
        var actions=new ArrayList<Button>();
        actions.add(new Button(0,0,0,tracked?"取消追踪":"追踪",
                () -> { if (tracked) ClientGuide.untrack(); else ClientGuide.track(n.id()); }));
        if (p.status()==Status.READY && !p.claimed())
            actions.add(new Button(0,0,0,"领取奖励",() -> ClientGuide.claim(n.id())));
        for (var link : GuideAtlas.links(n)) {
            if (link.type().equals("planet")) continue;
            if (link.type().equals("jei") && !net.neoforged.fml.ModList.get().isLoaded("jei")) continue;
            if (link.type().equals("ponder") && !net.neoforged.fml.ModList.get().isLoaded("ponder")) continue;
            String label=switch (link.type()) {
                case "jei" -> link.id().equals("shipping_box:shipping_box") ? "售货箱配方" : "JEI 配方";
                case "ponder" -> "思索";
                default -> GuideText.link(link);
            };
            actions.add(new Button(0,0,0,label,() -> {
            var mc=Minecraft.getInstance();
            GuideLinks.open(link,mc.screen,msg -> mc.gui.getChat().addMessage(Component.literal(msg)));
            }));
        }
        int cols=w>=140 ? 2 : 1, width=(w-4*(cols-1))/cols;
        for (int i=0;i<actions.size();i++) {
            Button b=actions.get(i);
            int left=x+i%cols*(width+4), top=y+i/cols*26;
            boolean hover=view.hovers(left,top,width,22);
            pen.rect(left,top,width,22,hover?0xff2a2e26:0xff1d1f1a);
            pen.rect(left,top,3,22,Ui.CYAN);
            pen.label(b.text,Type.Face.STRONG,12,left+7,top+15,width-10,Pen.Align.LEFT,hover?Ui.GOLD:Ui.TEXT);
            buttons.add(new Button(left,top,width,b.text,b.action));
        }
        return y+26*((actions.size()+cols-1)/cols)+4;
    }

    public static String objectives(Progress p) {
        var n=p.node();
        StringJoiner lines=new StringJoiner("\n");
        if (n.mode().equals("any")) lines.add("前置满足任一项即可");
        for (int i=0;i<n.goals().size();i++) {
            var g=n.goals().get(i);
            lines.add(GuideText.goal(n,g)+"  "+GuideAtlas.count(p.counts().get(i),g.count()));
        }
        for (var r:n.rewards()) lines.add((p.claimed()?"已领取 · ":"奖励 · ")+GuideText.reward(n,r));
        return lines.toString();
    }

    private static String title(String id) {
        var p=get(PackJournal.PREFIX+id);
        return p==null ? "个人路线" : p.node().title();
    }
}
