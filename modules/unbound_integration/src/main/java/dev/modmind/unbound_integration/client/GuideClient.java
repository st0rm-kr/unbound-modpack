package dev.modmind.unbound_integration.client;

import com.mojang.brigadier.Command;
import dev.modmind.unbound_integration.ClientGuide;
import dev.modmind.unbound_integration.GuideModel.*;
import dev.modmind.unbound_integration.ModMindEntry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

import static net.minecraft.commands.Commands.literal;
import static dev.modmind.unbound_integration.client.GuideLayout.Box;

@EventBusSubscriber(modid = ModMindEntry.MOD_ID, value = Dist.CLIENT)
public final class GuideClient {
    private GuideClient() {}
    private static Snapshot last;
    private static Progress tracked;
    // A local HUD pin only. Do not replace the server's tracked task or carry this across worlds.
    static net.minecraft.resources.ResourceLocation trackedWonder;
    private static boolean pendingOpen;
    private static Screen hinted;
    private static String hint;
    private static long hintUntil;

    static void planetHint(Screen screen, String world) {
        hinted = screen;
        hint = "目标 · " + world + "  未观测时请先使用望远镜";
        hintUntil = Util.getMillis()+6500;
        // On a compact journal there may be no external gutter for the hint.
        if (screen.height < 294) Minecraft.getInstance().gui.getChat().addMessage(Component.literal(hint));
    }

    @SubscribeEvent
    public static void read(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide() && event.getEntity()==Minecraft.getInstance().player
                && dev.modmind.unbound_integration.JournalItem.matches(event.getItemStack())) pendingOpen=true;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (pendingOpen) {
            pendingOpen = false;
            if (mc.player != null && mc.screen == null) {
                var journal = new PackJournalScreen();
                mc.setScreen(journal);
                if (mc.screen == journal) journal.show(me.moltea.unbound.client.gui.JournalFrame.Tab.PATH);
            }
        }
    }
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        pendingOpen = false;
        hinted = null;
        last = null;
        tracked = null;
        trackedWonder = null;
    }

    @SubscribeEvent
    public static void drawHint(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (screen != hinted || Util.getMillis() >= hintUntil || screen.height < 294) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = Math.min(screen.width-4,GuidePaint.font().width(hint)+14);
        Box box = new Box((screen.width-w)/2,screen.height-16,w,14);
        GuidePaint.panel(g,box,GuidePaint.INK,GuidePaint.EDGE);
        GuidePaint.center(g,hint,box.cx(),box.cy(),w-4,GuidePaint.CYAN);
    }
    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(literal("ubguide").executes(ctx -> {
            // ChatScreen closes after dispatch. Only open after that, without replacing a new destination.
            pendingOpen = true;
            return Command.SINGLE_SUCCESS;
        }).then(literal("stop").executes(ctx -> {
            if (trackedWonder != null) {
                trackedWonder = null;
                ctx.getSource().sendSuccess(() -> Component.literal("已取消巨构缺料追踪"),false);
                return Command.SINGLE_SUCCESS;
            }
            if (ClientGuide.current().map(s -> !s.tracked().isEmpty()).orElse(false) && ClientGuide.untrack()) {
                ctx.getSource().sendSuccess(() -> Component.literal("已请求取消追踪"),false);
                return Command.SINGLE_SUCCESS;
            }
            ctx.getSource().sendFailure(Component.literal("当前没有可取消的追踪"));
            return 0;
        })));
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null || mc.getDebugOverlay().showDebugScreen()) return;
        Snapshot view = ClientGuide.current().orElse(null);
        if (last != view) {
            last = view;
            tracked = GuideAtlas.hud(view);
        }
        GuiGraphics g = event.getGuiGraphics();
        if (trackedWonder != null) {
            if (MegaJournalAccess.available()) MegaJournalView.hud(g, tracked == null ? 6 : 66);
            else trackedWonder = null;
        }
        if (tracked == null) return;
        int n = tracked.node().goals().size();
        if (n == 0) return;
        int i = (int)((Util.getMillis()/4000) % n);
        var goal = tracked.node().goals().get(i);
        String prefix = n > 1 ? (i+1) + "/" + n + " " : "";
        String target = prefix + GuideText.goal(tracked.node(),goal);
        String counts = GuideText.status(tracked.status())+"  "+GuideAtlas.count(tracked.counts().get(i),goal.count());
        int w = GuideLayout.hudWidth(g.guiWidth(),GuidePaint.font().width(target),GuidePaint.font().width(counts));
        Box box = new Box(6,6,w,56);
        GuidePaint.panel(g,box,0xcf071422,0xff476275);
        int tint = GuidePaint.tint(tracked);
        g.fill(6,6,8,62,tint);
        GuidePaint.label(g,"无垠日志 · " + GuideText.clean(tracked.node().title()),13,11,w-13,tint);
        GuidePaint.label(g,target,13,23,w-13,GuidePaint.WHITE);
        GuidePaint.label(g,counts,13,34,w-13,tint);
        GuidePaint.bar(g,new Box(13,45,w-14,2),GuideAtlas.fraction(tracked),tint);
        GuidePaint.label(g,"取消追踪  /ubguide stop",13,50,w-13,GuidePaint.MUTED);
    }
}
