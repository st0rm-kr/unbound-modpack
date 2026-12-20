package dev.modmind.unbound_mega.client;

import dev.modmind.unbound_mega.machine.TargetMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static dev.modmind.unbound_mega.client.MegaTerminalUi.*;
import dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi;
import static dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi.*;

final class TargetScreen extends AbstractContainerScreen<TargetMenu> {
    private final UnboundLiveUi ui=new UnboundLiveUi();
    private int page;
    TargetScreen(TargetMenu menu,Inventory inventory,Component title) { super(menu,inventory,title); }
    @Override protected void init() {
        super.init();
        leftPos=topPos=0;
        imageWidth=width;
        imageHeight=height;
    }
    @Override public void removed() { ui.close(); super.removed(); }
    @Override public boolean mouseClicked(double x,double y,int b) {
        return ui.click(x,y,b)||super.mouseClicked(x,y,b);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {}
    @Override protected void renderBg(GuiGraphics g,float delta,int mx,int my) {
        ui.begin(this,g,mx,my);
        ui.header("太空电梯终端","LIFT","01","本地航线","选择轨道站 · 绑定并出发",!menu.targets.isEmpty());
        ui.bold("可达站点",72,348,440,CREAM);
        ui.text(tr("fare"),72,420,480,CYAN);
        if(menu.targets.isEmpty()) ui.text(tr("noTargets"),72,500,480,DIM);
        for(int row=0;row<4;row++) {
            int index=page*4+row;
            if(index>=menu.targets.size()) break;
            var target=menu.targets.get(index);
            int y=284+188*row;
            boolean hot=ui.over(600,y,1248,172);
            ui.box(600,y,1248,172,hot?0xFF343631:CELL);
            ui.box(600,y,7,172,hot?ORANGE:CYAN);
            ui.bold(station(target.id().toString()),638,y+36,640,CREAM);
            if(target.bound()) ui.badge(788,y+98);
            ui.text("绑定并出发  →",1030,y+102,230,hot?ORANGE:DIM);
            ui.gauge(tr("stage"),number(target.stage()),"/ "+target.total(),target.stage()/(double)Math.max(1,target.total()),CYAN,1320,y+26,486);
            ui.hit(600,y,1248,172,()->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,index));
        }
        if(page>0) ui.button("<",72,904,90,64,false,()->page--);
        if((page+1)*4<menu.targets.size()) ui.button(">",420,904,90,64,false,()->page++);
        ui.bold((page+1)+" / "+((menu.targets.size()+3)/4),216,914,180,CREAM);
        ui.finish(g);
    }
}
