package dev.modmind.unbound_equipment.client;

import dev.modmind.unbound_equipment.*;
import dev.modmind.unbound_equipment.compat.unbound.UnboundLiveUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.List;

public final class StationScreen extends AbstractContainerScreen<StationMenu> {
    private final UnboundLiveUi ui=new UnboundLiveUi();
    private String hoveredModule;

    public StationScreen(StationMenu menu,Inventory inv,Component title){
        super(menu,inv,title);
    }

    @Override protected void init(){
        imageWidth=width;
        imageHeight=height;
        super.init();
        leftPos=topPos=0;
        ui.initSlots(this,menu);
    }

    private static Component label(String name){
        return Component.translatable("ue.refit."+name);
    }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        renderBg(g,partial,mx,my);
    }

    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        hoveredModule=ui.station(this,menu,playerInventoryTitle,g,mx,my);
    }

    @Override protected void renderSlotHighlight(GuiGraphics g,net.minecraft.world.inventory.Slot slot,
                                                  int mx,int my,float partial){
        // The scene paints hover behind the item, leaving its count and durability visible.
        if(slot.index>=43) super.renderSlotHighlight(g,slot,mx,my,partial);
    }

    @Override public void removed(){
        ui.removed();
        super.removed();
    }

    @Override protected void renderLabels(GuiGraphics g,int mx,int my){}

    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);
        if(!menu.getCarried().isEmpty()) return;
        if(hoveredModule!=null){
            g.renderComponentTooltip(font,List.of(Component.translatable("item.unbound_equipment."+hoveredModule),
                Component.translatable("ue.desc."+hoveredModule)),mx,my);
            return;
        }
        for(int i=0;i<=Modules.SLOTS;i++){
            var slot=menu.getSlot(i);
            if(!isHovering(slot.x,slot.y,16,16,mx,my)) continue;
            if(slot.hasItem() && i>0){
                var stack=slot.getItem();
                var lines=new java.util.ArrayList<>(getTooltipFromContainerItem(stack));
                String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                lines.add(Component.translatable("ue.desc."+id));
                g.renderComponentTooltip(font,lines,mx,my);
                return;
            }
            if(!slot.hasItem()){
                g.renderTooltip(font,label(i==0?"device":slot.isActive()?"unique":"requires"),mx,my);
                return;
            }
        }
        renderTooltip(g,mx,my);
    }
}
