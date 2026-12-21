package dev.modmind.pocketbosses.client;

import java.util.*;
import com.mojang.math.Axis;
import dev.modmind.pocketbosses.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.*;

public final class PocketBossCodexScreen extends Screen {
    private final Map<ResourceLocation,PocketBossEntity> models=new HashMap<>();
    private int x,y,page,source;
    private static final int SIZE=9;
    private BossDefinition selected;
    private List<String> sources;
    private List<BossDefinition> entries;
    private Network.Book current;
    public PocketBossCodexScreen() { super(label("title")); }
    private static Component label(String key,Object... args) { return Component.translatable("ui.pocketbosses."+key,args); }
    @Override public boolean isPauseScreen() { return false; }
    @Override protected void init() { x=(width-310)/2; y=(height-212)/2; filter(); }
    private void filter() {
        current=Network.clientBook;
        sources=new ArrayList<>(List.of(""));
        current.roster().stream().map(BossDefinition::sourceModId).distinct().forEach(sources::add);
        source=source%sources.size();
        entries=current.roster().stream().filter(d -> source==0 || d.sourceModId().equals(sources.get(source))).toList();
        page=Mth.clamp(page,0,java.lang.Math.max(0,(entries.size()-1)/SIZE));
        if (selected==null || !entries.contains(selected)) selected=entries.isEmpty()?null:entries.get(page*SIZE);
    }
    private void text(GuiGraphics g,Component c,int dx,int dy,int color,int max) {
        g.drawString(font,font.plainSubstrByWidth(c.getString(),max),x+dx,y+dy,color,false);
    }
    private void button(GuiGraphics g,int dx,int dy,int w,Component c,boolean active) {
        g.fill(x+dx,y+dy,x+dx+w,y+dy+16,active?0xff25635f:0xff2f3953);
        g.drawCenteredString(font,font.plainSubstrByWidth(c.getString(),w-4),x+dx+w/2,y+dy+4,active?0xffacffe8:0xffe4e7fa);
    }
    private void preview(GuiGraphics g,BossDefinition d,int px,int py,int scale,boolean locked,float tick) {
        var pet=models.computeIfAbsent(d.entityId(),k -> new PocketBossEntity(ModMindEntry.PET.get(),minecraft.level));
        pet.preview(d);
        pet.tickCount=(int)tick;
        pet.yBodyRotO=pet.yBodyRot=180;
        pet.yHeadRotO=pet.yHeadRot=180;
        float turn=scale>32 ? tick*.031f : Mth.sin(tick*.036f)*.49f;
        PocketBossRenderer.silhouette=locked;
        try {
            InventoryScreen.renderEntityInInventory(g,x+px,y+py,scale,new Vector3f(),
                Axis.ZP.rotationDegrees(180).mul(Axis.XP.rotationDegrees(-9)).mul(Axis.YP.rotation(turn)),null,pet);
        } finally { PocketBossRenderer.silhouette=false; }
    }
    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        super.render(g,mx,my,delta);
        if (current!=Network.clientBook) filter();
        var data=current.data();
        int total=current.roster().size();
        long unlocked=current.roster().stream().filter(d -> data.unlockedBosses.contains(d.entityId())).count();
        float t=minecraft.player.tickCount+delta;
        g.fill(x-1,y-1,x+311,y+213,0xff697496);
        g.fillGradient(x,y,x+310,y+212,0xff1c2138,0xff101323);
        g.fill(x+145,y+9,x+146,y+203,0xff3d4762);
        text(g,title,9,9,0xffffdc8d,95);
        text(g,Component.literal(unlocked+" / "+total),98,9,0xffa3f4dc,46);
        button(g,8,23,129,source==0?label("all"):Component.literal(sources.get(source)),source!=0);
        BossDefinition tooltip=null;
        for(int i=0;i<SIZE && page*SIZE+i<entries.size();i++) {
            var d=entries.get(page*SIZE+i);
            int dx=9+43*(i%3),dy=44+44*(i/3);
            boolean known=data.unlockedBosses.contains(d.entityId()),hover=inside(mx,my,dx,dy,41,42);
            if (hover) tooltip=d;
            g.fill(x+dx,y+dy,x+dx+41,y+dy+42,d.equals(selected)?0xffffd585:hover?0xff88dfec:0xff374360);
            g.fill(x+dx+1,y+dy+1,x+dx+40,y+dy+41,known?0xff242e49:0xff46506a);
            preview(g,d,dx+20,dy+34,26,!known,t);
            if (!known) text(g,Component.literal("?"),dx+32,dy+3,0xffdae5ff,7);
            if (d.entityId().equals(data.preferredPrimaryBoss)) text(g,Component.literal("★"),dx+3,dy+3,0xffffd585,10);
        }
        button(g,9,185,29,Component.literal("<"),false);
        button(g,108,185,29,Component.literal(">"),false);
        g.drawCenteredString(font,(page+1)+" / "+java.lang.Math.max(1,(entries.size()+8)/9),x+72,y+189,0xffc4cde4);
        if (selected!=null) {
            var d=selected;
            boolean known=data.unlockedBosses.contains(d.entityId());
            int tint=known?0xff000000|d.signature().color:0xffbcc9e8;
            text(g,known?d.name():label("locked"),154,9,tint,148);
            text(g,Component.literal(d.sourceModId()),154,21,0xff9aaaca,148);
            g.fillGradient(x+154,y+34,x+302,y+98,0xff303d5a,0xff1a223b);
            preview(g,d,228,91,49,!known,t);
            if (known) {
                text(g,label("kills",data.killCounts.getOrDefault(d.entityId(),0),d.stats().ultimateCooldown()/20),154,102,0xffe5e8f2,149);
                text(g,label("passive",d.signature().label("passive")),154,115,0xff94ebcb,149);
                text(g,Component.literal(ClientEvents.CAST.getTranslatedKeyMessage().getString()+" · ").append(d.signature().label("ultimate")),154,127,tint,149);
                var owned=minecraft.level.getEntitiesOfClass(PocketBossEntity.class,minecraft.player.getBoundingBox().inflate(32),
                    pet -> pet.isOwnedBy(minecraft.player) && pet.bossId().equals(d.entityId())).stream()
                    .min(Comparator.comparingDouble(p -> p.getUUID().equals(data.preferredPet)?-1:p.distanceToSqr(minecraft.player))).orElse(null);
                text(g,owned==null?label("base",(int)d.stats().maxHp(),(int)d.stats().attack()):label("growth",owned.rank(),owned.xp(),owned.affection()),154,140,0xffc2d2ed,149);
                text(g,label("gear",owned==null?0:owned.equipped()),154,152,0xffc2d2ed,149);
                boolean primary=d.entityId().equals(data.preferredPrimaryBoss);
                button(g,154,168,148,label(primary?"primary":"select"),primary);
            } else {
                g.drawWordWrap(font,label("hint",d.name()),x+155,y+111,144,0xffe2e8fa);
            }
        }
        button(g,154,188,148,label(data.cosmeticsOnly?"cosmetic":"combat"),data.cosmeticsOnly);
        if (selected!=null && data.unlockedBosses.contains(selected.entityId()) && inside(mx,my,154,113,148,26)) {
            var s=selected.signature();
            g.renderComponentTooltip(font,List.of(s.label("passive"),s.label("ultimate").copy().withColor(s.color),
                label("pattern."+s.pattern.name().toLowerCase(Locale.ROOT)),
                label("impact."+s.impact.name().toLowerCase(Locale.ROOT))),mx,my);
        } else if (tooltip!=null) g.renderTooltip(font,data.unlockedBosses.contains(tooltip.entityId())?tooltip.name():label("hint",tooltip.name()),mx,my);
    }
    private boolean inside(double mx,double my,int dx,int dy,int w,int h) {
        return mx>=x+dx && my>=y+dy && mx<x+dx+w && my<y+dy+h;
    }
    @Override public boolean mouseClicked(double mx,double my,int key) {
        if (key!=0) return super.mouseClicked(mx,my,key);
        if (inside(mx,my,8,23,129,16)) { source++; page=0; selected=null; filter(); }
        else if (inside(mx,my,9,185,29,16) || inside(mx,my,108,185,29,16)) {
            page+=mx-x<75?-1:1;
            selected=null; filter();
        } else if (inside(mx,my,154,188,148,16)) PacketDistributor.sendToServer(new Network.Choice("toggle"));
        else if (inside(mx,my,154,168,148,16) && selected!=null && current.data().unlockedBosses.contains(selected.entityId()))
            PacketDistributor.sendToServer(new Network.Choice(selected.entityId().toString()));
        else for(int i=0;i<SIZE && page*SIZE+i<entries.size();i++)
            if (inside(mx,my,9+43*(i%3),44+44*(i/3),41,42)) selected=entries.get(page*SIZE+i);
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if (ClientEvents.BOOK.matches(key,scan)) { onClose(); return true; }
        return super.keyPressed(key,scan,modifiers);
    }
}
