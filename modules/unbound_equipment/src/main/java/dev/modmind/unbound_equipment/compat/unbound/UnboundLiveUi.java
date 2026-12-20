package dev.modmind.unbound_equipment.compat.unbound;

import dev.modmind.unbound_equipment.*;
import dev.modmind.unbound_equipment.Regulator.Action;
import dev.modmind.unbound_equipment.client.mixin.SlotPosition;
import me.moltea.unbound.client.gui.Ui;
import me.moltea.unbound.client.gui.live.LiveColumn;
import me.moltea.unbound.client.gui.live.LiveNumbers;
import me.moltea.unbound.client.gui.live.LiveScene;
import me.moltea.unbound.client.gui.live.Pen;
import me.moltea.unbound.client.gui.live.Type.Face;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.function.Consumer;

public final class UnboundLiveUi {
    private static final int ORANGE=0xffff631c, CREAM=0xffefe9d8, DIM=0xffa09e92, CHARCOAL=0xff222320;
    private final LiveScene scene=new LiveScene();
    private final Pen pen=scene.pen;
    private final long openedAt=Util.getMillis();
    private RefitLayout layout;

    public void removed(){ scene.removed(); }

    private RefitLayout metrics(Screen screen){
        var stage=scene.stage();
        float gui=(float)Minecraft.getInstance().getWindow().getGuiScale();
        return new RefitLayout(stage.x()/gui,stage.y()/gui,stage.point()/gui,screen.width,screen.height);
    }

    public void initSlots(Screen screen,StationMenu menu){
        scene.frame(screen,0,0,Util.getMillis());
        position(menu,metrics(screen));
    }

    private void position(StationMenu menu,RefitLayout next){
        if(next.equals(layout)) return;
        layout=next;
        // Keep the original slot instances, indices, handlers and quick-move ranges.
        for(int i=0;i<7+36;i++){
            var slot=(SlotPosition)menu.getSlot(i);
            slot.unboundEquipment$setX(layout.slotX(i));
            slot.unboundEquipment$setY(layout.slotY(i));
        }
    }

    private long begin(Screen screen,GuiGraphics g,int mx,int my,String tier){
        long now=Util.getMillis();
        scene.frame(screen,mx,my,now);
        float fade=LiveScene.opening(now,openedAt);
        g.fill(0,0,screen.width,screen.height,LiveScene.scrim(fade));
        g.flush();
        pen.fade(fade);
        // The final slab/state argument in 0.18.2 is the right edge in stage units.
        scene.slab(screen.getTitle().getString(),"MK",tier,ORANGE,CREAM,LiveScene.RIGHT);
        return now;
    }


    private static String refit(String key){ return Component.translatable("ue.refit."+key).getString(); }
    private static String climate(String key){ return Component.translatable("ue.regulator."+key).getString(); }

    private void power(String label,int stored,int max,float y,int color){
        scene.gauge(label,LiveNumbers.group(stored),"/ "+LiveNumbers.group(max)+" FE",
            max>0?(float)stored/max:0,color,false,72,y,416);
    }

    private void projection(GuiGraphics g,ItemStack item,float x,float y,float size,long now){
        if(item.isEmpty()) return;
        float s=size*layout.scale()/16;
        g.pose().pushPose();
        g.pose().translate(layout.left()+(x-size/2)*layout.scale(),
            layout.top()+(y-size/2+7*Math.sin(now/470.0))*layout.scale(),0);
        g.pose().scale(s,s,1);
        g.renderItem(item,0,0);
        g.pose().popPose();
    }

    public String station(Screen screen,StationMenu menu,Component inventory,GuiGraphics g,int mx,int my){
        long now=begin(screen,g,mx,my,"IV");
        position(menu,metrics(screen));
        var device=menu.device();
        boolean perpetual=device.getItem() instanceof PowerArmor;
        var cell=perpetual || device.isEmpty()?null:Power.of(device);
        int energy=cell==null?0:cell.getEnergyStored();
        int count=0;
        for(int i=1;i<=Modules.SLOTS;i++) if(menu.getSlot(i).hasItem()) count++;
        String usage=count+" / "+Modules.SLOTS;
        scene.state(device.isEmpty()?refit("insert"):refit("matrix")+"   "+usage,
            count==0?refit("idle"):refit("unique"),device.isEmpty()?ORANGE:CREAM,false,now,LiveScene.RIGHT);
        if(perpetual) scene.gauge(refit("core"),"∞","",1,CREAM,false,72,686,416);
        else power(refit("cell"),energy,cell==null?0:cell.getMaxEnergyStored(),686,CREAM);
        power(refit("buffer"),menu.energy(),Power.BUFFER,868,ORANGE);
        boolean compact=layout.compact();
        float center=compact?820:920;
        float size=compact?148:236;
        scene.call(device.isEmpty()?refit("cell"):device.getHoverName().getString(),
            device.isEmpty()?refit("insert"):perpetual?refit("core"):LiveNumbers.group(energy)+" FE",72,320,388,
            new float[]{center-size*.46f,423});
        if(device.isEmpty()){
            pen.hatch(center-size*.36f,418-size*.36f,size*.72f,size*.72f,0,CHARCOAL,0xff353631);
            pen.rect(center-28,416,56,4,CREAM);
            pen.rect(center-2,390,4,56,CREAM);
        }
        float bagX=layout.u(layout.bagLeft()),bagY=layout.v(layout.bagTop());
        if(!compact){
            pen.label(inventory.getString(),Face.TITLE,29,bagX,bagY-18,600,Pen.Align.LEFT,DIM);
            pen.label(refit("matrix")+"   "+usage,Face.TITLE,32,1360,285,480,Pen.Align.LEFT,CREAM);
            LiveColumn.gauge(pen,1360,296,480,count/(float)Modules.SLOTS,"",ORANGE);
        }else{
            pen.label(refit("matrix")+"   "+usage,Face.TITLE,30,bagX,bagY-78,
                3*RefitLayout.PITCH/layout.scale()-10,Pen.Align.LEFT,CREAM);
        }

        String hovered=null;
        for(int i=0;i<43;i++){
            var slot=menu.getSlot(i);
            boolean module=i>0 && i<=Modules.SLOTS;
            boolean hot=mx>=slot.x-1 && mx<slot.x+17 && my>=slot.y-1 && my<slot.y+17;
            float unit=1/layout.scale();
            float x=layout.u(slot.x),y=layout.v(slot.y);
            float side=16*unit;
            int color=hot || (i<=Modules.SLOTS && slot.hasItem())?ORANGE:CHARCOAL;
            pen.rect(x-unit,y-unit,18*unit,18*unit,0xff111210);
            if(module && !slot.isActive()) pen.hatch(x,y,side,side,0,CHARCOAL,0xff41413c);
            else pen.rect(x,y,side,side,color);
            if(!module || compact) continue;
            float tx=x+side+18,cy=y+side/2;
            if(!slot.hasItem()){
                pen.label(refit("socket")+"  0"+i,Face.LABEL,26,tx,cy+9,1848-tx,Pen.Align.LEFT,DIM);
                continue;
            }
            String id=BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).getPath();
            boolean over=scene.over(tx,cy-44,1848-tx,88);
            if(over) hovered=id;
            pen.rect(tx,cy-26,5,52,perpetual?CREAM:ORANGE);
            pen.label(slot.getItem().getHoverName().getString(),Face.STRONG,29,tx+16,cy-3,1832-tx,
                Pen.Align.LEFT,over?ORANGE:CREAM);
            pen.label(Component.translatable("ue.desc."+id).getString(),Face.TEXT,23,tx+16,cy+27,
                1832-tx,Pen.Align.LEFT,DIM);
        }
        pen.submit(g);
        projection(g,device,center,418,size,now);
        return hovered;
    }

    public boolean click(Screen screen,double x,double y){
        return scene.click(LiveScene.x(screen,x),LiveScene.y(screen,y));
    }

    private void focus(net.minecraft.client.gui.components.Button button,float x,float y,float w,float h){
        // Non-rendered vanilla widgets retain focus traversal, narration and keyboard activation.
        button.setRectangle(layout.x(x+w)-layout.x(x),layout.y(y+h)-layout.y(y),layout.x(x),layout.y(y));
        if(button.isFocused()) pen.rect(x,y+h+4,w,4,ORANGE);
    }

    public void regulator(Screen screen,GuiGraphics g,int mx,int my,ItemStack item,String dimension,
                          Action weather,Action phase,int minutes,Component status,boolean warning,
                          net.minecraft.client.gui.components.Button[] buttons,Consumer<Action> send){
        long now=begin(screen,g,mx,my,"II");
        layout=metrics(screen);
        String sky=weather==null?climate("no_air"):Component.translatable(weather.key()).getString();
        String time=String.format(java.util.Locale.ROOT,"%02d:%02d",minutes/60,minutes%60);
        scene.state(sky,dimension,weather==null || warning?ORANGE:CREAM,warning,now,LiveScene.RIGHT);
        var cell=Power.of(item);
        int energy=cell.getEnergyStored();
        scene.gauge(climate("phase"),time,"/ 24 h",minutes/1440f,CREAM,false,72,686,416);
        power(climate("cell"),energy,cell.getMaxEnergyStored(),868,ORANGE);
        scene.call(climate("weather"),sky,180,386,440,new float[]{818,524});
        scene.call(climate("phase"),time,1100,300,268,new float[]{1030,420});
        for(int i=0;i<60;i++){
            double angle=i*Math.PI/30;
            float dx=(float)Math.sin(angle),dy=-(float)Math.cos(angle);
            int radius=i%5==0?201:214;
            pen.line(940+dx*radius,556+dy*radius,940+dx*224,556+dy*224,3,
                i*24<minutes?ORANGE:Ui.alpha(CREAM,.38f));
        }
        pen.label(status.getString(),Face.STRONG,33,940,872,748,Pen.Align.CENTER,CREAM);
        LiveColumn.gauge(pen,688,902,504,energy/(float)Regulator.COST,Regulator.COST+" FE",ORANGE);

        var actions=Action.values();
        String[] names=new String[3];
        for(int i=0;i<3;i++) names[i]=buttons[i].getMessage().getString();
        float x=1304;
        scene.caption(climate("weather"),x,390,544,Pen.Align.LEFT);
        scene.tabs(names,weather==null?-1:weather.ordinal(),x,440,68,i->send.accept(actions[i]));
        for(int i=0;i<3;i++){
            float w=pen.width(LiveNumbers.upper(names[i]),Face.TITLE,28)+36;
            // LiveScene omits the selected tab's click zone. Reapplying weather resets its duration.
            if(weather==actions[i]) scene.zone(x,440,w,68,buttons[i]::onPress);
            focus(buttons[i],x,440,w,68);
            x+=w+4;
        }
        scene.caption(climate("phase"),1304,586,544,Pen.Align.LEFT);
        for(int i=3;i<actions.length;i++){
            float bx=1304+(i-3)%2*276,by=636+(i-3)/2*88;
            scene.button(buttons[i].getMessage().getString(),bx,by,268,76,true,
                actions[i]==phase?CREAM:0,buttons[i]::onPress);
            focus(buttons[i],bx,by,268,76);
        }
        pen.submit(g);
        projection(g,item,940,556,268,now);
    }
}
