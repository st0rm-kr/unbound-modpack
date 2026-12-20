package dev.modmind.unbound_mega.client;

import dev.modmind.unbound_mega.machine.*;
import dev.modmind.unbound_mega.core.type.PlanetYields;
import dev.modmind.unbound_mega.mixin.SlotPosition;
import dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi;
import static dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi.*;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import static dev.modmind.unbound_mega.client.MegaTerminalUi.*;
import static dev.modmind.unbound_mega.machine.Machines.Role.*;

final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private final UnboundLiveUi ui=new UnboundLiveUi();
    private EditBox channel;
    private LogisticsMode pending;
    private int offset,channelIndex;
    private CompoundTag data;
    private CargoLayout layout;
    private float x,w,leftWidth,diagramX,diagramWidth;
    private boolean wide;
    private static final float TOP=286;

    MachineScreen(MachineMenu menu,Inventory inv,Component title) { super(menu,inv,title); }
    @Override protected void init() {
        super.init();
        leftPos=topPos=0;
        imageWidth=width;
        imageHeight=height;
        ui.measure(this,0,0);
        positionSlots();
        if(menu.role!=PLANETARY_LOGISTICS_PAD) return;
        String value=channel==null?menu.channel:channel.getValue();
        channel=addRenderableWidget(new EditBox(font,0,0,60,11,Component.literal(tr("channel"))));
        channel.setBordered(false);
        channel.setTextColor(CYAN);
        channel.setMaxLength(32);
        channel.setValue(value);
        channel.setHint(Component.literal(tr("channel")));
        positionInput();
    }
    private void positionInput() {
        channel.setPosition(ui.x(x+14),ui.y(410)-4);
        channel.setWidth(ui.x(1834)-channel.getX());
    }
    private void positionSlots() {
        var next=CargoLayout.at(ui.scale(),ui.x(0),ui.y(0));
        if(next.equals(layout) && wide==(ui.scale()>=.25f)) return;
        layout=next;
        for(int i=0;i<63;i++) {
            var slot=(SlotPosition)menu.getSlot(i);
            slot.unboundMega$setX(layout.x(i));
            slot.unboundMega$setY(layout.y(i));
        }
        wide=ui.scale()>=.25f;
        float end=ui.sx(layout.left()+9*layout.pitch());
        x=wide?1240:end+36;
        diagramX=wide?end+44:72;
        diagramWidth=(wide?x:ui.sx(layout.left()))-diagramX-32;
        leftWidth=wide?342:diagramWidth;
        w=1848-x;
        if(channel!=null) positionInput();
    }
    @Override public void removed() { ui.close(); super.removed(); }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if(channel!=null && channel.isFocused() && key!=256)
            return channel.keyPressed(key,scan,modifiers)||minecraft.options.keyInventory.matches(key,scan);
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean mouseClicked(double a,double b,int button) {
        if(!ui.click(a,b,button)) return super.mouseClicked(a,b,button);
        if(channel!=null) setFocused(null);
        return true;
    }
    @Override public boolean mouseScrolled(double a,double b,double dx,double dy) {
        if(ui.sx(a)<x) return super.mouseScrolled(a,b,dx,dy);
        int step=dy<0?1:-1;
        if(menu.role==MASS_LAUNCHER || menu.role==ORBITAL_DROP_RECEIVER) offset=Math.max(0,offset+step);
        else ui.scroll(step);
        return true;
    }
    @Override protected void renderLabels(GuiGraphics g,int a,int b) {}
    @Override protected boolean isHovering(int x,int y,int width,int height,double mx,double my) {
        if(layout!=null && width==16 && height==16) return layout.contains(x,y,mx,my);
        return super.isHovering(x,y,width,height,mx,my);
    }
    @Override public int getSlotColor(int index) { return 0; }
    @Override public void render(GuiGraphics g,int a,int b,float partial) {
        super.render(g,a,b,partial);
        renderTooltip(g,a,b);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int a,int b) {
        ui.begin(this,g,a,b);
        positionSlots();
        var sync=CosmosNetwork.channelPeers;
        data=sync!=null && sync.pos().equals(menu.pos) && sync.data().getInt("menu")==menu.containerId?sync.data():new CompoundTag();
        var bound=rows(data,"projects").stream().filter(p->p.getString("id").equals(data.getString("bound"))).findFirst().orElse(new CompoundTag());
        int cargo=0,ready=0;
        float pitch=layout.pitch()/ui.scale();
        for(int i=0;i<63;i++) {
            var slot=menu.getSlot(i);
            int tint=CELL;
            if(i<27 && slot.hasItem()) {
                cargo++;
                String key=BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).toString();
                if(menu.role==MASS_LAUNCHER && bound.getCompound("missing").contains(key)) { tint=CYAN; ready++; }
            }
            if(isHovering(slot.x,slot.y,16,16,a,b)) tint=ORANGE;
            int inset=(layout.pitch()-16)/2;
            float l=ui.sx(slot.x-inset),t=ui.sy(slot.y-inset);
            ui.box(l,t,pitch,pitch,INK);
            ui.box(l+2,t+2,pitch-4,pitch-4,tint);
        }
        boolean active=switch(menu.role) {
            case MASS_LAUNCHER -> data.getBoolean("recentTransfer");
            case ORBITAL_DROP_RECEIVER -> data.getBoolean("recentTransfer")||data.getInt("senderCargoSlots")>0;
            case ORBITAL_DROP_SENDER -> cargo>0 && !rows(bound,"pads").isEmpty();
            default -> data.getBoolean("active");
        };
        String state=tr(active?"working":"standby");
        String detail=switch(menu.role) {
            case MASS_LAUNCHER -> cargo==0?"将所需材料放入上方投射货舱即可自动发射":"匹配建材 · "+ready+" 货位";
            case ORBITAL_DROP_RECEIVER -> dropStatus();
            case ORBITAL_DROP_SENDER -> "重力空投 · 无需供电";
            case MANTLE_DRILL_ANCHOR,RIFT_TAP_ANCHOR -> "物理针柱直连抽取 · 无需供电";
            case PLANETARY_LOGISTICS_PAD -> tr(menu.mode().name())+" · "+data.getString("channel");
            default -> host(data.getString("host"));
        };
        String code=switch(menu.role) {
            case MASS_LAUNCHER -> "ML"; case PLANETARY_LOGISTICS_PAD -> "PL";
            case ORBITAL_DROP_RECEIVER -> "RX"; case ORBITAL_DROP_SENDER -> "TX";
            case ORBITAL_HARVESTER_CORE -> "OH"; case STELLAR_FORGE_CORE -> "SF";
            case MANTLE_DRILL_ANCHOR -> "MD"; default -> "RT";
        };
        ui.header(title.getString(),"PORT",code,state,detail,active);
        float l=ui.sx(layout.left()),t=ui.sy(layout.top());
        String caption=switch(menu.role) {
            case MASS_LAUNCHER -> "投射货舱";
            case ORBITAL_DROP_RECEIVER,ORBITAL_DROP_SENDER -> "空投货舱";
            default -> "机器货舱";
        };
        ui.bold(caption+"   "+cargo+"/27",l,t-44,9*pitch,CREAM);
        ui.bold("玩家物品栏",l,t+3*pitch+layout.gap()/ui.scale()-44,9*pitch,CREAM);
        diagram(state,code);
        boolean powered=switch(menu.role) {
            case MASS_LAUNCHER,PLANETARY_LOGISTICS_PAD,STELLAR_FORGE_CORE,ORBITAL_HARVESTER_CORE -> true;
            default -> false;
        };
        if(powered) {
            ui.gauge("储能",formatFe(menu.energy()),"/ "+formatFe(menu.maxEnergy())+" FE",menu.energy()/(double)Math.max(1,menu.maxEnergy()),CYAN,72,wide?896:688,leftWidth);
            boolean forge=menu.role==STELLAR_FORGE_CORE;
            int max=forge?1000:menu.role==ORBITAL_HARVESTER_CORE?Math.max(1,data.getInt("period")):20;
            ui.gauge(forge?"锻造进度":"工作周期",forge?number(menu.progress()/10):number(menu.progress()),forge?"%":"/ "+max+" t",menu.progress()/(double)max,ORANGE,wide?458:72,wide?896:878,leftWidth);
        } else {
            ui.bold(menu.role==MANTLE_DRILL_ANCHOR||menu.role==RIFT_TAP_ANCHOR?"物理针柱直连抽取 · 无需供电":"重力空投 · 无需供电",wide?464:72,wide?908:772,wide?620:leftWidth,CYAN);
            ui.gauge("货舱占用",number(cargo),"/ 27 货位",cargo/27.0,ORANGE,72,wide?896:878,leftWidth);
        }
        switch(menu.role) {
            case MASS_LAUNCHER,ORBITAL_DROP_RECEIVER -> targets();
            case PLANETARY_LOGISTICS_PAD -> logistics();
            default -> telemetry(bound);
        }
        ui.finish(g);
    }
    private void diagram(String state,String code) {
        float cx=diagramX+diagramWidth/2,cy=wide?582:492,r=Math.min(114,diagramWidth*.245f);
        for(int i=-4;i<=4;i++) {
            float d=i*r/4;
            for(int sign:new int[]{1,-1})
                ui.line(cx+d-r,cy+62+sign*(d+r)/2,cx+d+r,cy+62+sign*(d-r)/2,0x405CE0E8);
        }
        for(int i=0;i<3;i++) {
            float y=cy-64+i*48;
            ui.path(i==0?ORANGE:CREAM,cx-r,y,cx,y-r/2,cx+r,y,cx,y+r/2,cx-r,y);
        }
        for(int i=-1;i<=1;i++) {
            float y=cy-64+(i==0?r/2:0);
            ui.path(CREAM,cx+i*r,y,cx+i*r,y+96);
        }
        switch(menu.role) {
            case MASS_LAUNCHER -> {
                for(int i=-1;i<=1;i+=2) ui.path(CYAN,cx+i*14,cy-50,cx+r+i*14,cy-116);
            }
            case MANTLE_DRILL_ANCHOR,RIFT_TAP_ANCHOR ->
                    ui.path(CYAN,cx-14,cy-69,cx,cy-116,cx+14,cy-69,cx,cy+102,cx-14,cy-69);
            case PLANETARY_LOGISTICS_PAD,ORBITAL_HARVESTER_CORE -> {
                for(int sign:new int[]{-1,1}) ui.path(CYAN,cx+sign*r,cy-24,cx+sign*r*1.54f,cy-56,
                        cx+sign*r*1.54f,cy-18,cx+sign*r,cy+14);
            }
            case ORBITAL_DROP_RECEIVER,ORBITAL_DROP_SENDER -> {
                int sign=menu.role==ORBITAL_DROP_SENDER?-1:1;
                ui.path(CYAN,cx-24,cy-11,cx,cy-11+sign*24,cx+24,cy-11);
            }
            default -> {
                for(int i=-2;i<=2;i++) ui.path(ORANGE,cx+i*12,cy-42,cx+i*12,cy+16);
            }
        }
        ui.call(code+"  /  "+state,"侧面 / 底面均可接管道",diagramX,wide?332:278,diagramWidth,cx+r,cy-16);
    }
    private String host(String id) {
        String key=data.getCompound("names").getString(id);
        return key.isEmpty()?body(id):name(key,id);
    }
    private String dropStatus() {
        if(!data.contains("bound")) return "请选择轨道站";
        if(!data.getBoolean("senderOnline")) return "轨道发射舱离线";
        int n=data.getInt("senderCargoSlots");
        return n==0?"待机：轨道站空投发射舱内暂无货物":"轨道发射舱在线 · 待投货位 "+n+"/27";
    }
    private void targets() {
        boolean launcher=menu.role==MASS_LAUNCHER;
        var projects=rows(data,"projects").stream().filter(p->p.getBoolean("selectable")).toList();
        ui.bold(launcher?"投射工程":"轨道链路",x,TOP,w,CREAM);
        ui.text(launcher?"每批最多 256 件 · 50 FE / 件":dropStatus(),x,340,w,CYAN);
        if(projects.isEmpty()) {
            ui.details(x,410,w,540);
            ui.paragraph(tr(!launcher?"empty":rows(data,"projects").isEmpty()?"notice":"finished"));
            ui.end();
            return;
        }
        offset=Math.clamp(offset,0,Math.max(0,projects.size()-3));
        for(int i=offset;i<Math.min(offset+3,projects.size());i++) {
            var p=projects.get(i);
            float y=398+(i-offset)*183;
            String id=p.getString("id");
            boolean on=id.equals(data.getString("bound"));
            ui.box(x,y,w,168,ui.over(x,y,w,168)?0xFF353630:CELL);
            ui.bold(blueprint(p.getString("blueprint")),x+14,y+12,w-180,CREAM);
            if(on) ui.badge(x+w-10,y+8);
            ui.text(host(p.getString("target"))+" · "+tr(p.getString("orbit")),x+14,y+56,w-28,DIM);
            int n=p.getInt("stage"),max=p.getInt("total");
            ui.text(tr("stage")+" "+n+"/"+max,x+14,y+96,138,CYAN);
            String needed=materials(p.getCompound("missing"));
            if(launcher && !needed.isEmpty()) ui.text(needed,x+156,y+96,w-172,CREAM);
            ui.box(x+14,y+144,(w-28)*(n+p.getFloat("fraction"))/Math.max(1,max),6,ORANGE);
            ui.hit(x,y,w,168,()->PacketDistributor.sendToServer(new CosmosNetwork.TerminalPayload(menu.pos,ResourceLocation.parse(id))));
        }
        if(offset>0) ui.button("<",x,958,64,54,false,()->offset--);
        if(offset+3<projects.size()) ui.button(">",x+w-64,958,64,54,false,()->offset++);
        ui.text((offset+1)+" – "+Math.min(offset+3,projects.size())+" / "+projects.size(),x+88,970,w-176,DIM);
    }
    private String coords(CompoundTag row) { return "("+BlockPos.of(row.getLong("pos")).toShortString()+")"; }
    private void logistics() {
        var mode=pending==null?menu.mode():pending;
        var modes=LogisticsMode.values();
        ui.tabs(java.util.Arrays.stream(modes).map(m->tr(m.name())).toArray(String[]::new),mode.ordinal(),x,TOP,i->pending=modes[i]);
        ui.box(x,366,w,88,CELL);
        ui.box(x,452,w,2,CYAN);
        var names=data.getCompound("channels").getAllKeys().stream().sorted().toList();
        if(!names.isEmpty()) {
            channelIndex=Math.floorMod(channelIndex,names.size());
            String key=names.get(channelIndex);
            ui.button(key,x,472,w-76,56,false,()->channel.setValue(key));
            ui.button(">",x+w-64,472,64,56,false,()->channelIndex++);
        }
        ui.button(tr("apply"),x,546,w,64,true,()->{
            PacketDistributor.sendToServer(new CosmosNetwork.ConfigureLogisticsPayload(menu.pos,mode,channel.getValue()));
            pending=null;
            ui.reset();
        });
        ui.details(x,642,w,390);
        String diagnostic=data.getString("padDiagnostic");
        ui.paragraph(diagnostic.isEmpty()?tr("standby"):I18n.get(diagnostic,data.getInt("pairedPads")));
        var peers=rows(data,"peers");
        ui.heading(tr("online")+" ×"+peers.size()+" · "+data.getString("channel"));
        for(var p:peers) ui.paragraph(tr(p.getString("mode").equals("SUPPLY")?"send":"receive")+" "+coords(p)+" · "+
                Math.round(Math.sqrt(menu.pos.distSqr(BlockPos.of(p.getLong("pos")))))+tr("blocks"));
        ui.end();
    }
    private void telemetry(CompoundTag bound) {
        String id=data.getString("host");
        ui.details(x,TOP,w,744);
        ui.heading(host(id));
        switch(menu.role) {
            case ORBITAL_DROP_SENDER -> {
                var pads=rows(bound,"pads");
                ui.heading(tr("receivers")+" ×"+pads.size());
                if(pads.isEmpty()) ui.paragraph(tr("guidance"));
                for(var pad:pads) ui.paragraph(body(pad.getString("dim"))+" "+coords(pad));
            }
            case STELLAR_FORGE_CORE -> {
                ui.heading(tr("siphon"));
                String recipe=data.getString("forgeRecipe");
                ui.paragraph(recipe.isEmpty()?tr("idle"):item(recipe));
                ForgeProcess.RECIPES.stream().filter(r->r.result().toString().equals(recipe)).findFirst()
                        .ifPresent(r->ui.paragraph(number(data.getInt("forgePaid"))+" / "+number(r.cost())+" FE"));
                ui.paragraph(tr("input")+" 01–26  ·  "+tr("output")+" 27");
                if(recipe.isEmpty()) for(var r:ForgeProcess.RECIPES) {
                    ui.heading(item(r.result().toString())+" · "+formatFe(r.cost())+" FE");
                    for(var ingredient:r.ingredients()) ui.paragraph(item(ingredient.id().toString())+" × "+ingredient.count());
                }
            }
            case ORBITAL_HARVESTER_CORE -> {
                if(!id.isEmpty()) {
                    var pool=PlanetYields.pool(ResourceLocation.parse(id));
                    boolean full=true;
                    for(int i=0;i<27;i++) {
                        var stack=menu.getSlot(i).getItem();
                        if(stack.isEmpty() || stack.getCount()<stack.getMaxStackSize() && pool.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                            full=false;
                            break;
                        }
                    }
                    ui.heading(tr("fleet")+" · "+tr(!data.getBoolean("built")?"standby":full?"full":menu.energy()<data.getLong("cost")?"low":"working"));
                }
                ui.paragraph(number(data.getLong("cost"))+" FE / "+data.getInt("period")+" t");
                ui.heading(tr("pool"));
                if(!id.isEmpty()) for(var v:PlanetYields.pool(ResourceLocation.parse(id))) ui.paragraph(item(v.toString()));
            }
            default -> {
                ui.heading(tr("needle")+" · "+tr(data.getBoolean("built")?"online":data.contains("bound")?"building":"offline"));
                ui.paragraph(tr("board"));
            }
        }
        ui.end();
    }
}
