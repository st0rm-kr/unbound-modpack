package dev.modmind.unbound_mega.client;

import dev.modmind.unbound_mega.machine.CosmosNetwork.*;
import dev.modmind.unbound_mega.core.type.PlanetYields;
import dev.modmind.unbound_mega_api.compat.TargetKind;
import dev.modmind.unbound_mega_api.definition.*;
import java.util.*;
import dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi;
import static dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import static dev.modmind.unbound_mega.client.MegaTerminalUi.*;

public final class HolotableScreen extends Screen {
    private final UnboundLiveUi ui=new UnboundLiveUi();
    private CosmosSyncPayload snapshot;
    private CompoundTag data;
    private List<CompoundTag> systems,bodies,projects;
    private String system="",selected="",armed="";
    private int orbitIndex,choice,scroll,ticks;
    private boolean overview;
    private double deadline;
    private double orbitTime, lastFrame=Double.NaN, orbitRate=1;
    private static final List<String> TYPES=List.of("dyson_ring","stellar_forge","ringworld","orbital_hub","orbital_harvester","mantle_drill","wormhole_tap");

    public HolotableScreen(CosmosSyncPayload packet) {
        super(Component.translatable("block.unbound_mega.command_holotable"));
        update(packet);
    }
    static void receive(CosmosSyncPayload msg) {
        var mc=Minecraft.getInstance();
        if (!msg.data().getBoolean("refresh")) mc.setScreen(new HolotableScreen(msg));
        else if (mc.screen instanceof HolotableScreen screen && screen.snapshot.pos().equals(msg.pos())) screen.update(msg);
    }
    private void update(CosmosSyncPayload packet) {
        snapshot=packet;
        data=packet.data();
        projects=rows(data,"projects");
        systems=rows(data,"systems").stream().sorted(Comparator.comparingInt(s->s.getInt("order"))).toList();
        if (!systems.isEmpty() && systems.stream().noneMatch(s->s.getString("id").equals(system))) system=systems.getFirst().getString("id");
        bodies=rows(data,"targets").stream().filter(b->b.getString("system").equals(system))
                .sorted(Comparator.comparingDouble(b->b.getString("kind").equals("STAR")?-1:b.getDouble("radius"))).toList();
        if (bodies.stream().noneMatch(b->matches(b) && known(b)))
            select(bodies.stream().filter(this::known).findFirst().map(b->b.getString("id")).orElse(""));
    }
    private boolean known(CompoundTag b) { return data.getCompound("discovered").getBoolean(b.getString("id")); }
    private boolean matches(CompoundTag b) { return selected.equals(b.getString("id")); }
    private void select(String id) {
        ui.reset(); selected=id; orbitIndex=choice=0; armed="";
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() {
        if (++ticks%20==0) PacketDistributor.sendToServer(new TerminalPayload(snapshot.pos(),null));
    }
    @Override public boolean mouseClicked(double x,double y,int b) { return ui.click(x,y,b)||super.mouseClicked(x,y,b); }
    @Override public void removed() { ui.close(); super.removed(); }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        int step=dy<0?1:-1;
        if(overview) scroll=Math.max(0,scroll+step);
        else if(ui.sx(x)>=1190) ui.scroll(step);
        else {
            var ids=bodies.stream().filter(this::known).map(b->b.getString("id")).toList();
            if(!ids.isEmpty()) select(ids.get(Math.floorMod(ids.indexOf(selected)+step,ids.size())));
        }
        return true;
    }
    private String label(CompoundTag b) { return known(b)?name(b.getString("key"),b.getString("id")):"??? · "+tr("unknown"); }
    private String targetName(String id) {
        for (var b:rows(data,"targets")) if (id.equals(b.getString("id"))) return name(b.getString("key"),id);
        return body(id);
    }
    private String rates() {
        return "全服采矿速率 "+number(data.getLong("oreRate"))+" / 秒  ·  戴森电网负载 "+number(data.getLong("gridLoad"))+" FE/t";
    }
    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        ui.begin(this,g,mx,my);
        var all=rows(data,"targets");
        long known=all.stream().filter(this::known).count();
        int power=data.getInt("power");
        // Display convention: 1 FE = 1 J, 20 ticks per second. Keep the actual FE/t alongside.
        String mw=String.format(Locale.ROOT,"%.3f",power/50000.0);
        ui.header("全息星图指挥沙盘","SYS","01",tr(data.getBoolean("hub")?"online":"offline"),
                rates(),data.getBoolean("hub"));
        var names=new ArrayList<String>();
        int index=-1;
        for(var sys:systems) {
            String id=sys.getString("id");
            if(id.equals(system)) index=names.size();
            names.add(name(sys.getString("key"),id));
        }
        names.add("全服态势");
        ui.systemTabs(names,overview?systems.size():index,72,282,1776,i->{
            overview=i==systems.size();
            armed="";
            if(!overview) { system=systems.get(i).getString("id"); select(""); update(snapshot); }
        });
        // Integrate velocity so entering the map never changes the current phase.
        double dt=Double.isNaN(lastFrame)?0:ui.time-lastFrame;
        lastFrame=ui.time;
        double rate=!overview && ui.over(72,350,1080,510)?.15:1;
        double blend=-Math.expm1(-10*dt);
        orbitTime+=rate*dt+(orbitRate-rate)*blend/10;
        orbitRate+=(rate-orbitRate)*blend;
        if(overview) dashboard();
        else {
            chart();
            drawer();
        }
        ui.gauge("戴森电网 · 阶段 "+data.getInt("gridStage")+"/3",mw,"MW",data.getInt("gridStage")/3.0,CYAN,72,884,480);
        ui.gauge(tr("mapped"),number(known),"/ "+all.size(),known/(double)Math.max(1,all.size()),ORANGE,622,884,500);
        ui.finish(g);
    }
    private void chart() {
        int cx=610,cy=622;
        boolean center=!bodies.isEmpty() && (bodies.getFirst().getString("kind").equals("STAR")||bodies.getFirst().getString("kind").endsWith("DOMAIN"));
        int count=bodies.size()-(center?1:0);
        int rings=Math.min(6,count);
        for(int k=1;k<=rings;k++) {
            float f=.21f+.79f*k/rings;
            float[] ellipse=new float[194];
            for(int j=0;j<=96;j++) {
                double a=Math.PI*j/48;
                ellipse[j*2]=cx+490*f*(float)Math.cos(a);
                ellipse[j*2+1]=cy+206*f*(float)Math.sin(a);
            }
            ui.path(0x565CE0E8,ellipse);
        }
        float tx=0,ty=0;
        String callout="",kind="";
        for(int i=0;i<bodies.size();i++) {
            var b=bodies.get(i);
            int j=i-(center?1:0);
            int ring=j<0?0:1+j%rings;
            double angularSpeed = ring == 0 ? 0.0 : (0.28 / Math.pow(ring, 0.75)) * (ring % 2 == 0 ? 1.0 : -0.82);
            double angle=ring*2.4+(j<0?0:2*Math.PI*(j/rings)/(1+(count-ring)/rings))+angularSpeed*orbitTime;
            double f=ring==0?0:.21+.79*ring/rings;
            float x=cx+(float)(490*f*Math.cos(angle)),y=cy+(float)(206*f*Math.sin(angle));
            boolean hot=ui.over(x-20,y-20,40,40);
            int color=!known(b)?DIM:matches(b)||hot?CREAM:switch(b.getString("kind")) {
                case "STAR","VENT_DOMAIN" -> ORANGE;
                case "RIFT_DOMAIN" -> 0xFFBA87FF;
                case "GAS_GIANT" -> 0xFFFFBB78;
                default -> CYAN;
            };
            int r=ring==0?22:known(b)?10:6;
            if(ring==0) {
                float radius=34+3*(float)Math.sin(ui.time*2);
                float[] corona=new float[98];
                for(int k=0;k<=48;k++) {
                    double a=k*Math.PI/24;
                    corona[2*k]=x+radius*(float)Math.cos(a);
                    corona[2*k+1]=y+radius*(float)Math.sin(a);
                }
                ui.path(0x65000000|(color&0xFFFFFF),corona);
            } else {
                float px=x,py=y;
                for(int k=1;k<=8;k++) {
                    double a=angle-Math.copySign(.032*k,angularSpeed);
                    float ax=cx+(float)(490*f*Math.cos(a)),ay=cy+(float)(206*f*Math.sin(a));
                    ui.path(((9-k)*18<<24)|(color&0xFFFFFF),px,py,ax,ay);
                    px=ax; py=ay;
                }
            }
            for(int n=3;n>0;n--) ui.disc(x,y,r+n*5,(color&0xFFFFFF)|0x18000000);
            ui.disc(x,y,r,color);
            String id=b.getString("id");
            if(known(b)) ui.hit(x-20,y-20,40,40,()->select(id));
            if(projects.stream().anyMatch(p->id.equals(p.getString("target")))) ui.box(x+12,y-20,9,9,ORANGE);
            int row=0;
            for (var player : rows(data,"players")) {
                if (!id.equals(player.getString("bodyId"))) continue;
                boolean docked=player.contains("stationId");
                float px=x+(x>785?-26:26), py=y+(y>634?-1:1)*(30+29*row++);
                int glow=docked?ORANGE:CYAN;
                ui.disc(px,py,10+2*(float)Math.sin(ui.time*4),0x44000000|(glow&0xffffff));
                ui.disc(px,py,5,glow);
                String text=player.getString("name")+(docked?" · "+MegaTerminalUi.station(player.getString("stationId")):"");
                ui.text(text,x>785?px-329:px+13,py-16,316,CREAM);
            }
            if(matches(b)) {
                tx=x; ty=y; callout=label(b); kind=tr(b.getString("kind"));
                ui.path(ORANGE,x-r-9,y,x,y-r-9,x+r+9,y,x,y+r+9,x-r-9,y);
            }
            if(hot) ui.text(known(b)?label(b):tr("locked"),740,356,400,CREAM);
        }
        if(!callout.isEmpty()) {
            ui.line(72,430,tx,ty,0xFFFFFFFF);
            ui.bold(callout,72,356,400,CREAM);
            ui.text(kind,72,394,400,CYAN);
        }
    }
    private boolean focused(CompoundTag p) { return p.getString("id").equals(data.getString("focus")); }
    private void focus(CompoundTag p,int x,int y,int w) {
        ui.button(focused(p)?"已设为投射器焦点":"设为投射器焦点",x,y,w,66,true,
                ()->PacketDistributor.sendToServer(new FocusProjectPayload(snapshot.pos(),ResourceLocation.parse(p.getString("id")))));
        if(focused(p)) ui.box(x+14,y+27,12,12,INK);
    }
    private void drawer() {
        int x=1200,w=648;
        var b=bodies.stream().filter(this::matches).findFirst().orElse(null);
        if(b==null) { ui.text(tr("locked"),x,386,w,DIM); return; }
        String kind=b.getString("kind");
        var local=projects.stream().filter(p->selected.equals(p.getString("target"))).toList();
        var slots=Arrays.stream(OrbitRole.values()).filter(o->TYPES.stream().anyMatch(t->allowed(kind,o,t))).toList();
        var orbit=slots.isEmpty()?null:slots.get(orbitIndex%slots.size());
        var active=local.stream().filter(p->orbit!=null&&orbit.name().equals(p.getString("orbit"))).findFirst().orElse(null);
        var options=TYPES.stream().filter(t->orbit!=null&&allowed(kind,orbit,t)&&local.stream().noneMatch(p->p.getString("blueprint").equals("unbound_mega:"+t))).toList();
        String type=active!=null?ResourceLocation.parse(active.getString("blueprint")).getPath():
                options.isEmpty()?"":options.get(choice%options.size());
        String id="unbound_mega:"+type;
        ui.bold(label(b)+"  /  "+tr(kind),x,366,w,CREAM);
        if(slots.isEmpty()) { ui.text(tr("unavailable"),x,450,w,DIM); return; }
        ui.tabs(slots.stream().map(o->tr(o.name())).toArray(String[]::new),slots.indexOf(orbit),x,426,i->{
            orbitIndex=i;choice=0;armed="";ui.reset();
        });
        if(type.isEmpty()) { ui.text(tr("unavailable"),x,520,w,DIM); return; }
        if(active==null && options.size()>1)
            ui.button(blueprint(id)+"    /    "+tr("switch"),x,502,w,56,false,()->{choice++;armed="";ui.reset();});
        else ui.bold(blueprint(id),x,506,w,CYAN);
        var preview=data.getCompound("preview");
        var cost=active!=null?active.getCompound("missing"):preview.getCompound(preview.contains(selected+"|"+type)?selected+"|"+type:type);
        ui.details(x,580,w,340);
        if(active!=null) {
            int n=active.getInt("stage"),max=active.getInt("total");
            ui.meter((n+active.getDouble("fraction"))/Math.max(1,max),tr(n>=max?"done":"building")+" "+n+" / "+max);
        }
        if(!cost.isEmpty()) {
            ui.heading(tr(active==null?"first":"need"));
            for(var k:cost.getAllKeys().stream().sorted().toList()) ui.paragraph(item(k)+"   × "+number(cost.getLong(k)));
        }
        ui.heading(tr("production"));
        ui.paragraph(tr(type));
        if(type.equals("orbital_harvester")||kind.endsWith("DOMAIN"))
            ui.paragraph(String.join(" · ",PlanetYields.pool(ResourceLocation.parse(selected)).stream().map(v->item(v.toString())).toList()));
        ui.end();
        if(active!=null) {
            if(active.getInt("total")>0 && active.getInt("stage")>=active.getInt("total")) {
                ui.bold("工程已完工",x,966,w,CYAN);
            } else {
                focus(active,x,950,w);
            }
            return;
        }
        String key=selected+orbit+id;
        boolean confirm=key.equals(armed)&&ui.time<deadline;
        ui.button(confirm?tr("confirm"):"正式立项启动工程",x,950,w,66,true,()->{
            if(!key.equals(armed)||ui.time>=deadline) { armed=key;deadline=ui.time+4;return; }
            armed="";
            PacketDistributor.sendToServer(new CommissionPayload(snapshot.pos(),ResourceLocation.parse(selected),orbit,ResourceLocation.parse(id)));
        });
    }
    private boolean allowed(String kind,OrbitRole o,String type) {
        return BlueprintCompliance.isAllowed(TargetKind.valueOf(kind),o,ResourceLocation.parse("unbound_mega:"+type));
    }
    private void dashboard() {
        var channels=data.getCompound("channels");
        var keys=channels.getAllKeys().stream().sorted().toList();
        int total=projects.size()+keys.size();
        scroll=Math.clamp(scroll,0,Math.max(0,total-4));
        ui.bold(tr("projects")+" "+projects.size()+"    /    "+tr("channels")+" "+keys.size()+"    /    "+tr("sails")+" "+number(data.getLong("sails"))+"    /    "+tr("nodes")+" "+number(data.getLong("nodes")),72,366,1700,CREAM);
        for(int i=scroll;i<Math.min(total,scroll+4);i++) {
            int top=428+106*(i-scroll);
            ui.box(72,top,1776,94,CELL);
            if(i<projects.size()) {
                var p=projects.get(i);
                ui.bold(targetName(p.getString("target"))+" · "+tr(p.getString("orbit"))+" · "+blueprint(p.getString("blueprint")),96,top+5,1250,CYAN);
                ui.text(tr("stage")+" "+p.getInt("stage")+"/"+p.getInt("total")+"   ·   "+tr("pads")+" ×"+rows(p,"pads").size()+"   "+materials(p.getCompound("missing")),96,top+50,1250,CREAM);
                if(p.getInt("total")>0 && p.getInt("stage")>=p.getInt("total")) {
                    ui.bold("已完工",1540,top+28,280,CYAN);
                } else {
                    focus(p,1400,top+14,428);
                }
            } else {
                String k=keys.get(i-projects.size());
                ui.text(k+" ×"+channels.getInt(k),96,top+28,1650,CREAM);
            }
        }
        ui.text(rates(),1150,875,684,CYAN);
        if(total>4) ui.text("滚轮翻页   "+(scroll+1)+" – "+(scroll+4)+" / "+total,1360,934,488,DIM);
    }
}
