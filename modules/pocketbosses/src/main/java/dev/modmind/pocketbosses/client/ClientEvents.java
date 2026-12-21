package dev.modmind.pocketbosses.client;

import dev.modmind.pocketbosses.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid=ModMindEntry.MOD_ID,value=Dist.CLIENT)
public final class ClientEvents {
    static final KeyMapping CAST=new KeyMapping("key.pocketbosses.cast_ultimate",GLFW.GLFW_KEY_V,"key.categories.pocketbosses");
    static final KeyMapping BOOK=new KeyMapping("key.pocketbosses.codex",GLFW.GLFW_KEY_O,"key.categories.pocketbosses");
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(CAST); e.register(BOOK); }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModMindEntry.PET.get(),PocketBossRenderer::new);
        e.registerBlockEntityRenderer(ModMindEntry.ALTAR_ENTITY.get(),RevivalAltarRenderer::new);
    }
    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.Item e) {
        e.register((stack,layer) -> {
            var snapshot=stack.get(ModMindEntry.SNAPSHOT.get());
            return layer==1 ? 0xff000000|(snapshot==null?0x7df1e4:snapshot.tint()) : -1;
        },ModMindEntry.EGG.get(),ModMindEntry.CORE.get());
    }
    @SubscribeEvent public static void book(PlayerInteractEvent.RightClickItem e) {
        if (e.getLevel().isClientSide && e.getItemStack().is(ModMindEntry.book())) open();
    }
    private static void open() {
        var mc=Minecraft.getInstance();
        if (mc.player!=null && mc.screen==null) mc.setScreen(new PocketBossCodexScreen());
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e) {
        var mc=Minecraft.getInstance();
        while (BOOK.consumeClick()) open();
        while (CAST.consumeClick()) if (mc.player!=null && mc.screen==null) PacketDistributor.sendToServer(new Network.CastUltimatePayload());
    }
    @SubscribeEvent public static void hud(RegisterGuiLayersEvent e) {
        e.registerAboveAll(ModMindEntry.id("companion"),(g,delta) -> draw(g));
    }
    private static void draw(GuiGraphics g) {
        var mc=Minecraft.getInstance();
        if (mc.player==null || mc.options.hideGui || !Config.HUD.get() || mc.screen!=null) return;
        var data=Network.clientBook.data();
        var pet=Network.following(mc.player,data,24);
        if (pet==null) return;
        int x=g.guiWidth()-131,y=g.guiHeight()-65;
        int tint=0xff000000|pet.style().color;
        g.fill(x,y,x+125,y+39,0xd8131829);
        g.fill(x,y,x+2,y+39,tint);
        g.drawString(mc.font,mc.font.plainSubstrByWidth(pet.getName().getString(),87),x+6,y+4,0xfff8f6e9);
        String hp=(int)Math.ceil(pet.getHealth())+"/"+(int)pet.getMaxHealth();
        g.drawString(mc.font,hp,x+120-mc.font.width(hp),y+4,0xff85efb0);
        g.fill(x+6,y+15,x+120,y+18,0xff333e52);
        g.fill(x+6,y+15,x+6+(int)(114*pet.getHealth()/pet.getMaxHealth()),y+18,0xff65dd9e);
        String label=data.cosmeticsOnly?Component.translatable("ui.pocketbosses.cosmetic").getString():
            CAST.getTranslatedKeyMessage().getString()+" · "+pet.style().label("ultimate").getString();
        g.drawString(mc.font,mc.font.plainSubstrByWidth(label,92),x+6,y+21,tint);
        if (!data.cosmeticsOnly && pet.cooldown()>0)
            g.drawString(mc.font,Component.translatable("ui.pocketbosses.seconds",(pet.cooldown()+19)/20),x+99,y+21,-1);
        g.fill(x+6,y+33,x+120,y+35,0xff333e52);
        g.fill(x+6,y+33,x+6+(int)(114*Math.max(0,1-pet.cooldown()/(float)pet.maxCooldown())),y+35,tint);
    }
}
