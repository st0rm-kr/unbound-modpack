package dev.modmind.unbound_equipment.client;

import dev.modmind.unbound_equipment.*;
import dev.modmind.unbound_equipment.Regulator.Action;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Locale;
import dev.modmind.unbound_equipment.compat.unbound.UnboundLiveUi;

@EventBusSubscriber(modid=ModMindEntry.ID,value=Dist.CLIENT)
public final class RegulatorScreen extends Screen {
    private final UnboundLiveUi ui=new UnboundLiveUi();
    private final Button[] buttons=new Button[Action.values().length];
    private Action weather,phase;
    private final InteractionHand hand;
    private int warning;

    private RegulatorScreen(InteractionHand hand){
        super(Component.translatable("item.unbound_equipment.atmosphere_regulator"));
        this.hand=hand;
    }
    @SubscribeEvent
    public static void open(PlayerInteractEvent.RightClickItem e){
        if(!e.getLevel().isClientSide || e.getEntity().isSpectator()
            || !e.getItemStack().is(ModMindEntry.item(Regulator.ID))) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        Minecraft.getInstance().setScreen(new RegulatorScreen(e.getHand()));
    }

    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if(warning>0) warning--;
        if(minecraft.player==null || !minecraft.player.getItemInHand(hand).is(ModMindEntry.item(Regulator.ID))) onClose();
    }
    private void send(Action action){
        warning=action.weather() && !Regulator.atmosphere(minecraft.level)?60:0;
        PacketDistributor.sendToServer(new Network.Adjust(action.ordinal(),hand==InteractionHand.OFF_HAND));
    }
    @Override protected void init(){
        for(Action action:Action.values()){
            buttons[action.ordinal()]=addWidget(Button.builder(Component.translatable(action.key()),b->send(action))
                .bounds(0,0,0,0).build());
        }
    }

    @Override public boolean mouseClicked(double x,double y,int button){
        if(button==0 && ui.click(this,x,y)){
            buttons[0].playDownSound(minecraft.getSoundManager());
            return true;
        }
        return super.mouseClicked(x,y,button);
    }

    @Override public void removed(){
        ui.removed();
        super.removed();
    }

    private Component label(String key,Object... args){
        return Component.translatable("ue.regulator."+key,args);
    }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float pt){
        var level=minecraft.level;
        var player=minecraft.player;
        if(level==null || player==null) return;
        int ticks=Math.floorMod(level.getDayTime(),24000);
        int minutes=(ticks+6000)%24000*60/1000;
        phase=switch(((ticks+3000)/6000)%4){
            case 0 -> Action.DAWN;
            case 1 -> Action.NOON;
            case 2 -> Action.DUSK;
            default -> Action.MIDNIGHT;
        };
        weather=!Regulator.atmosphere(level)?null:level.isThundering()?Action.THUNDER:
            level.isRaining()?Action.RAIN:Action.CLEAR;
        var stack=player.getItemInHand(hand);
        var cell=Power.of(stack);
        int energy=cell.getEnergyStored();
        float wait=player.getCooldowns().getCooldownPercent(stack.getItem(),pt);
        Component status=energy>=Regulator.COST?label("cost",Regulator.COST):wait>0?
            label("cooldown",String.format(Locale.ROOT,"%.1f",wait*Regulator.COOLDOWN/20)):label("offline");
        ui.regulator(this,g,mx,my,stack,level.dimension().location().toString(),weather,phase,
            minutes,status,warning>0,buttons,this::send);
    }
}
