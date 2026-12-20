package dev.modmind.unbound_mega.client;

import dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi;
import static dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi.*;
import dev.modmind.unbound_mega.orbit.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public final class CallerScreen extends Screen {
    private record Row(int index,String title,String detail) {}
    private static final List<String> TABS=List.of("轨道外卖空投","轨道回收上缴","轨道离子打击光束","轨道折跃与好友空降");
    private final UnboundLiveUi ui=new UnboundLiveUi();
    private final List<Row> stock=new ArrayList<>(),visible=new ArrayList<>();
    private final CompoundTag data;
    private String channel,query="";
    private int tab,page,focus,tier;
    private final boolean edit;
    private CallerScreen(CompoundTag data) {
        super(Component.literal("轨道战术呼叫终端"));
        this.data=data;
        channel=data.getString("channel");
        edit=data.contains("edit");
        focus=edit ? 1 : 0;
        append(data);
    }
    static void receive(CompoundTag data) {
        var game=Minecraft.getInstance();
        if (data.contains("fx")) dev.modmind.unbound_mega.client.render.SurfaceRenderer.effect(data);
        else if (!data.getBoolean("append")) game.setScreen(new CallerScreen(data));
        else if (game.screen instanceof CallerScreen screen) screen.append(data);
    }
    private void append(CompoundTag tag) {
        for (var raw : tag.getList("rows",10)) {
            var item=(CompoundTag)raw;
            var name=BuiltInRegistries.ITEM.get(ResourceLocation.parse(item.getString("id"))).getDescription().getString();
            String custom=item.getString("name");
            stock.add(new Row(stock.size(),name+(custom.equals(name)?"":" / "+custom),item.getLong("stock")+(item.getBoolean("craft")?"  [可合成]":"")));
        }
        filter();
    }
    private void filter() {
        visible.clear();
        String match=query.toLowerCase(Locale.ROOT);
        for (var row : stock) if (row.title.toLowerCase(Locale.ROOT).contains(match)) visible.add(row);
    }
    private void send(String op,int index,int amount) {
        new Caller.Command(op,channel,index,amount,data.getLong("pos")).send();
        if (!op.equals("channel")) onClose();
    }
    public void render(GuiGraphics graphics,int mx,int my,float partial) {
        ui.begin(this,graphics,mx,my);
        ui.box(0,0,1920,1080,0xf4111518);
        if (edit) {
            ui.box(420,350,1080,380,CELL);
            ui.bold(data.getString("edit"),480,399,900,CREAM);
            ui.button(channel+"_",480,480,950,72,false,() -> focus=1);
            ui.button("清空",480,600,220,60,false,() -> channel="");
            ui.button("确认保存",1110,600,320,60,true,() -> send("save",0,0));
        } else {
            ui.header("轨道战术呼叫终端","ORBITAL CONTROL","05 / B","阶段 "+data.getInt("stage"),data.getLong("fe")+" FE",true);
            ui.systemTabs(TABS,tab,170,282,1580,selected -> { tab=selected; page=0; focus=0; });
            ui.button("频道 / "+channel+(focus==1?"_":""),170,352,500,56,focus==1,() -> focus=1);
            ui.button("连接",680,352,160,56,false,() -> send("channel",0,0));
            if (tab==0) ui.button("搜索 / "+query+(focus==2?"_":""),870,352,880,56,focus==2,() -> focus=2);
            if (tab==1) ui.button("一键上缴矿石与建材",1060,352,690,56,true,() -> send("recover",-1,0));
            if (tab==2) strike(); else rows();
        }
        ui.finish(graphics);
    }
    private void strike() {
        ui.gauge("戴森电网",Long.toString(data.getLong("fe")),"FE",data.getLong("fe")/500000000d,CYAN,170,428,1580);
        for (int index=0;index<3;index++) {
            int choice=index;
            var spec=IonStrike.TIERS.get(index);
            int size=spec.radius()*2;
            ui.button("0"+(choice+1)+" / "+size+" x "+size+" / "+spec.cost()+" FE / "+spec.damage()+" 伤害",170,534+index*84,1580,70,tier==index,() -> tier=choice);
        }
        ui.text(data.getInt("stage")<2 ? "请在全息指挥台将当前星球轨道中枢升至阶段 2" : "预警 3 秒 / 清除目标高度以上的自然地形",170,796,1500,ORANGE);
        ui.button("启用潜行右键瞄准",170,872,720,68,false,() -> send("arm",tier,0));
        ui.button("锁定当前坐标发射",920,872,830,68,true,() -> send("strike",tier,0));
    }
    private void rows() {
        List<Row> list=visible;
        if (tab==1) {
            list=new ArrayList<>();
            for (int slot=0;slot<36;slot++) {
                var stack=minecraft.player.getInventory().getItem(slot);
                if (!stack.isEmpty() && !Surface.caller(stack)) list.add(new Row(slot,stack.getHoverName().getString(),"x"+stack.getCount()));
            }
        } else if (tab==3) {
            list=new ArrayList<>();
            for (var target : data.getList("targets",8)) list.add(new Row(list.size(),target.getAsString(),""));
        }
        if (list.isEmpty()) ui.text("暂无可用目标 / 请检查频道、区块和两端轨道中枢阶段",170,468,1400,DIM);
        int perPage=6;
        int last=Math.max(0,(list.size()-1)/perPage);
        page=Math.clamp(page,0,last);
        for (int line=0;line<perPage && page*perPage+line<list.size();line++) {
            var row=list.get(page*perPage+line);
            int top=428+line*78;
            ui.box(170,top,1580,64,CELL);
            ui.text(row.title,192,top+14,tab==3?1240:820,CREAM);
            ui.text(row.detail,1030,top+14,280,CYAN);
            if (tab==0) {
                int left=1330;
                for (int quantity : new int[]{1,16,64}) {
                    ui.button("+"+quantity,left,top+5,126,54,true,() -> send("supply",row.index,quantity));
                    left+=137;
                }
            } else ui.button(tab==1?"上缴":"转运",1450,top+5,280,54,true,() -> send(tab==1?"recover":"warp",row.index,0));
        }
        ui.button("上一页",170,954,240,54,false,() -> page--);
        ui.text((page+1)+" / "+(last+1),900,962,250,CREAM);
        ui.button("下一页",1510,954,240,54,false,() -> page++);
    }
    private void input(String value) {
        if (focus==1) channel=value.substring(0,Math.min(48,value.length()));
        else { query=value.substring(0,Math.min(48,value.length())); page=0; filter(); }
    }
    public boolean keyPressed(int key,int scan,int mods) {
        if (focus!=0) {
            String value=focus==1?channel:query;
            if (key==GLFW.GLFW_KEY_BACKSPACE) { input(value.substring(0,Math.max(0,value.length()-1))); return true; }
            if (isPaste(key)) { input(value+minecraft.keyboardHandler.getClipboard().strip()); return true; }
            if (key==GLFW.GLFW_KEY_ENTER) { if (focus==1) send(edit?"save":"channel",0,0); focus=0; return true; }
        }
        return super.keyPressed(key,scan,mods);
    }
    public boolean charTyped(char ch,int mods) {
        if (focus==0 || Character.isISOControl(ch)) return false;
        input((focus==1?channel:query)+ch); return true;
    }
    public boolean mouseClicked(double mx,double my,int button) { return ui.click(mx,my,button); }
    public boolean isPauseScreen() { return false; }
    public void removed() { ui.close(); }
}
