package dev.modmind.unbound_integration;

import java.nio.file.*;
import dev.modmind.unbound_integration.client.JournalNavigation;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import static dev.modmind.unbound_integration.GuideModel.*;
import static dev.modmind.unbound_integration.GuideRewards.Result;

public final class JournalRegression {
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static List<String> chapters(Snapshot view, boolean all) {
        return new JournalNavigation(view, key -> true)
                .visibleChapters(view.chapters(), c -> PackJournal.PREFIX+c.id(), all)
                .stream().map(Chapter::id).toList();
    }

    private static void frontier() {
        var ids=List.of(PackJournal.ITEM,"unbound_mega:mass_launcher","unbound_mega:extra",
                "unbound_equipment:stellar_scanner","unbound_equipment:armor").stream()
                .map(ResourceLocation::parse).toList();
        var registry=new HashSet<>(ids);
        registry.add(ResourceLocation.parse("minecraft:stone"));
        require(FrontierTab.contents(registry).equals(ids),"frontier order and scope");
        require(FrontierTab.contents(Set.of(ids.getFirst())).equals(ids.subList(0,1)),"optional mods");
        var tabs=new ArrayList<String>();
        FrontierTab.define((path,factory) -> tabs.add(ModMindEntry.MOD_ID+":"+path));
        require(tabs.equals(List.of("unbound_integration:unbound_frontier")),"creative tab registration");
    }

    private static void starterJournal() {
        var fresh = new CompoundTag();
        require(StarterJournal.claim(fresh, () -> false), "first login grants a journal");
        require(!StarterJournal.claim(fresh.copy(), () -> false), "no replacement on relog");
        var respawn = new CompoundTag();
        respawn.put(Player.PERSISTED_NBT_TAG, fresh.getCompound(Player.PERSISTED_NBT_TAG).copy());
        require(!StarterJournal.claim(respawn, () -> false), "no replacement after death");

        var owner = new CompoundTag();
        var persisted = new CompoundTag();
        persisted.putInt("other", 42);
        owner.put(Player.PERSISTED_NBT_TAG, persisted);
        require(!StarterJournal.claim(owner, () -> true), "already owns a journal");
        var saved = owner.getCompound(Player.PERSISTED_NBT_TAG);
        require(saved.getBoolean("unbound_integration:starter_journal_granted")
                && saved.getInt("other") == 42, "mark owner and preserve other data");
        require(!StarterJournal.claim(owner.copy(), () -> false), "lost crafted book stays lost");
    }

    public static void main(String[] args) throws Exception {
        starterJournal();
        GuideBook book = PackJournal.catalog();
        require(book.chapters().size()==22 && book.nodes().size()==227, "catalog size");
        frontier();
        var completed=new HashSet<String>();
        var trade=Set.of("prologue.market","harvest.ship","harvest.order");
        for (Node node:book.nodes()) {
            require(completed.containsAll(node.requires()),"dangling dependency "+node.id());
            require(node.links().stream().allMatch(l -> Set.of("jei","ponder","planet").contains(l.type())
                    && GuideBook.resource(l.id())), "invalid link "+node.id());
            if (trade.contains(node.id())) require(node.goals().contains(new Goal(
                    node.id().equals("harvest.ship")?"use":"item","shipping_box:shipping_box",1,null)),node.id());
            completed.add(node.id());
        }
        require(completed.containsAll(trade),"missing trade tasks");
        var actor = UUID.randomUUID();
        var token = UUID.randomUUID();
        var data = new GuideData();
        var person = data.player(actor);
        var progress = new GuideProgress(data,actor);
        require(progress.evaluate(book,token).find("secret.picnic")==null,"hidden");
        var fresh=progress.evaluate(book,token);
        require(chapters(fresh,false).equals(List.of("prologue")),"fresh chapters");
        require(chapters(fresh,true).size()==22 && chapters(fresh,false).size()==1,"toggle");
        require(JournalNavigation.offset(99,22,7)==15 && JournalNavigation.offset(-1,22,7)==0,"scroll");
        person.tracked="gears.iron";
        require(chapters(progress.evaluate(book,token),false).equals(List.of("prologue","gears")),"tracked");
        person.tracked="";
        data.observe(actor,"item",PackJournal.ITEM,1);
        require(chapters(progress.evaluate(book,token),false).contains("home"),"active");
        var welcome = progress.evaluate(book,token).find(PackJournal.WELCOME);
        require(welcome.status()==Status.READY,"journal welcome");
        data.observe(actor,"item","minecraft:wheat",1);
        data.observe(actor,"item","minecraft:carrot",8);
        data.observe(actor,"item","minecraft:bread",4);
        require(!progress.evaluate(book,token).find("prologue.market").achieved(),"box required");
        data.observe(actor,"item","shipping_box:shipping_box",1);
        var stocked=progress.evaluate(book,token);
        require(stocked.find("prologue.market").achieved() && !stocked.find("harvest.ship").achieved(),
                "holding a box is distinct from placing one");
        data.restoreStat(actor,"use","shipping_box:shipping_box",1);
        var shipped=progress.evaluate(book,token);
        require(trade.stream().allMatch(id -> shipped.find(id).achieved()),"shipping progression");
        person.wallet.pending().put(PackJournal.WELCOME,List.of(new Reward("coin","",3)));
        var payout = new GuideRewards.Payout() {
            int transfers;
            public boolean stage(Reward reward) { return reward.equals(new Reward("item","minecraft:emerald",3)); }
            public boolean commit() { transfers++; return true; }
        };
        for (var expected : List.of(Result.SUCCESS, Result.ALREADY)) {
            require(GuideRewards.settle(welcome,person.wallet,payout,()->true,w->person.wallet=w)==expected,
                    "claim "+expected);
        }
        require(payout.transfers==1 && person.wallet.pending().isEmpty(),"legacy payout once");
        for (Node n : book.nodes()) {
            require(n.scope().equals("personal"),n.id());
            for (Goal g : n.goals()) {
                require(Set.of("item","craft","dimension","advancement","use","meal").contains(g.type()),n.id());
                data.observe(actor,g.type(),g.id(),g.count());
            }
        }
        person.tracked="gears.iron";
        var saved=GuideData.load(data.save(new CompoundTag(),null),null);
        var view=new GuideProgress(saved,actor).evaluate(book,token);
        require(view.nodes().size()==227 && view.nodes().stream().allMatch(Progress::achieved),"unreachable nodes");
        require(chapters(view,false).size()==22,"completed chapters");
        require(view.find(PackJournal.WELCOME).claimed() && view.tracked().equals("gears.iron"),"persistence");
        require(!new GuideProgress(saved,UUID.randomUUID()).evaluate(book,token).find("gears.iron").achieved(),"personal");
        var parts = new ArrayList<GuideNetwork.Part>();
        GuideNetwork.split(view,parts::add);
        require(!parts.isEmpty(),"payload");
        var receiver = new GuideNetwork.Receiver();
        Snapshot decoded = null;
        for (var part : parts) decoded = receiver.accept(actor,part);
        require(view.equals(decoded),"packet round trip");
        require(new GuideNetwork.Request(GuideNetwork.Op.TRACK,book.version(),token,"gears.iron").matches(decoded),
                "tracking request");
        require(!new GuideNetwork.Request(GuideNetwork.Op.CLAIM,book.version(),UUID.randomUUID(),PackJournal.WELCOME)
                .matches(decoded),"stale claim");
        var report=Path.of(args[0]);
        Files.createDirectories(report.getParent());
        Files.writeString(report,"PASS starter journal first login, relog, respawn, existing owner, frontier registration, optional items, progressive/all/tracked chapters, scroll bounds, shipping stats, legacy payout migration, zero dangling prerequisites, 22 chapters, 227 reachable nodes, hidden goals, personal progress, claim once, NBT reload, tracking, "+parts.size()+" packet parts round trip, stale claim rejected\n");
    }
}
