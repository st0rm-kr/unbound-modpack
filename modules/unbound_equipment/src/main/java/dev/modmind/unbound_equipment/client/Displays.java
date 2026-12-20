package dev.modmind.unbound_equipment.client;

import dev.modmind.unbound_equipment.*;
import dev.modmind.unbound_equipment.compat.unbound.Integration;
import net.minecraft.client.*;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import static net.minecraft.client.renderer.RenderStateShard.*;
import net.minecraft.client.renderer.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import java.util.Locale;
import static dev.modmind.unbound_equipment.ModMindEntry.ID;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class Displays {
    private static final RenderType SONAR=RenderType.create("ue_sonar",DefaultVertexFormat.POSITION_COLOR_NORMAL,
        VertexFormat.Mode.LINES,4096,RenderType.CompositeState.builder()
            .setShaderState(RENDERTYPE_LINES_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL)
            .createCompositeState(false));
    private static final KeyMapping visor=key("visor",GLFW.GLFW_KEY_V),flight=key("flight",GLFW.GLFW_KEY_G),blink=key("blink",GLFW.GLFW_KEY_B);
    private static KeyMapping key(String action,int code){return new KeyMapping("key."+ID+"."+action,code,"category."+ID);}
    private static boolean lit,flying;
    private static float brightness;
    private static int previous,remaining;
    private static Network.Scan scan;
    private static Object world;
    public static float brightness(){return brightness;}
    public static void show(Network.Scan data){scan=data; remaining=120;}
    @EventBusSubscriber(modid=ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
            e.registerBlockEntityRenderer(ModMindEntry.ENTITY.get(),ctx->new ProjectionRenderer());
        }
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(visor);e.register(flight);e.register(blink);}
        @SubscribeEvent public static void screens(RegisterMenuScreensEvent e){e.register(ModMindEntry.MENU.get(),StationScreen::new);}
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if(mc.level!=world || p==null || !p.isAlive()){
            world=mc.level; remaining=previous=0; lit=flying=false; brightness=0;
            if(p==null || !p.isAlive()) return;
        }
        if(mc.isPaused()) return;
        if(remaining>0) remaining--;
        if(visor.consumeClick()) lit=!lit;
        boolean suitFlight=Modules.installed(Modules.chest(p),Modules.FLIGHT);
        if(flight.consumeClick()){
            if(suitFlight && p.mayFly() && !p.isSpectator()){
                p.getAbilities().flying=!p.getAbilities().flying;
                p.onUpdateAbilities();
            }else if(!suitFlight) flying=!flying;
        }
        if(suitFlight) flying=false;
        if(lit && (!Integration.active(p,Modules.VISOR)||!Integration.powered(p))) lit=false;
        if(flying && (!Integration.active(p,Modules.FLIGHT)||!Integration.powered(p))) flying=false;
        brightness+=((lit?1:0)-brightness)*0.18f;
        var o=mc.options;
        int bits=(lit?1:0)|(flying?2:0)|(o.keyJump.isDown()?4:0)|(blink.consumeClick()?128:0);
        if(flying) bits|=(o.keyUp.isDown()?8:0)|(o.keyDown.isDown()?16:0)|(o.keyLeft.isDown()?32:0)|(o.keyRight.isDown()?64:0);
        if(bits!=previous || bits!=0 && p.tickCount%4==0) PacketDistributor.sendToServer(new Network.Control(bits));
        previous=bits;
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.options.hideGui) return;
        var g=event.getGuiGraphics();
        if(flying || lit) g.drawString(mc.font,(lit?"◉ ":"")+(flying?"▲":""),9,7,0x4ce0f5);
        if(remaining<=0) return;
        var d=scan;
        String target="—";
        if(!d.targets().isEmpty()){
            var delta=d.targets().getFirst().getCenter().subtract(mc.player.position());
            int bearing=Math.floorMod((int)Math.round(Math.toDegrees(Math.atan2(delta.x,-delta.z))/45),8);
            target= new String[]{"N","NE","E","SE","S","SW","W","NW"}[bearing]+String.format(Locale.ROOT," %.1fm  ΔY %+.0f",delta.length(),delta.y);
        }
        g.fill(7,20,169,75,0xcb1e242e);
        g.fill(7,20,9,75,0xff4ce0f5);
        g.drawString(mc.font,Component.translatable("hud.ue.scan",d.targets().size()),14,25,0xe8b948);
        g.drawString(mc.font,Component.translatable("hud.ue.air",fmt(d.gravity()),Component.translatable(d.air()?"hud.ue.yes":"hud.ue.no"),d.oxygen()<0?"∞":d.oxygen()),14,37,0xcfd6df);
        g.drawString(mc.font,Component.translatable("hud.ue.heat",fmt(d.heat()),fmt(d.acid())),14,49,0xcfd6df);
        g.drawString(mc.font,target,14,61,0x4ce0f5);
    }
    private static String fmt(float f){return String.format(Locale.ROOT,"%.2f",f);}
    @SubscribeEvent public static void outline(RenderLevelStageEvent event){
        if(remaining<=0 || event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var pose=event.getPoseStack();
        var camera=event.getCamera().getPosition();
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        var lines=buffers.getBuffer(SONAR);
        pose.pushPose();
        pose.translate(-camera.x,-camera.y,-camera.z);
        for(var pos:scan.targets()) LevelRenderer.renderLineBox(pose,lines,new AABB(pos).inflate(0.012),0.3f,0.88f,0.96f,Math.min(1,remaining/15f));
        pose.popPose();
        buffers.endBatch(SONAR);
    }
}
