package dev.modmind.unbound_integration.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.modmind.unbound_integration.client.PackJournalScreen;
import me.moltea.unbound.client.Quality;
import me.moltea.unbound.client.gui.JournalFrame;
import me.moltea.unbound.client.gui.JournalFrame.Tab;
import me.moltea.unbound.client.gui.Ui;
import me.moltea.unbound.progress.GuideNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;
import java.util.function.Predicate;

@Mixin(value=JournalFrame.class,remap=false)
abstract class JournalFrameMixin {
    @Shadow private Ui.View view;
    @Unique private static final String INTEGRATION_HEADER="header(Lme/moltea/unbound/client/gui/JournalFrame$Rect;Lme/moltea/unbound/client/gui/JournalFrame$Tab;Lme/moltea/unbound/client/gui/JournalFrame$Line;I)Lme/moltea/unbound/client/gui/JournalFrame$Rect;";
    @Unique private static final String INTEGRATION_OWN="Lme/moltea/unbound/client/gui/JournalFrame$Tab;own()Z";

    @Inject(method="shown",at=@At("HEAD"),cancellable=true)
    private static void integration$links(CallbackInfoReturnable<List<Tab>> cir) {
        if (PackJournalScreen.active()) cir.setReturnValue(PackJournalScreen.megaAvailable()
                ? List.of(Tab.PATH,Tab.MANUAL) : List.of(Tab.PATH));
    }

    @Inject(method="tabTitle",at=@At("HEAD"),cancellable=true)
    private static void integration$megaTitle(Tab tab,CallbackInfoReturnable<String> cir) {
        if (tab==Tab.MANUAL && PackJournalScreen.megaAvailable())
            cir.setReturnValue(Component.translatable("tab.unbound_integration.mega").getString());
    }

    // MANUAL normally lives on the second row and opens a separate screen. Make it a
    // local tab for sizing, drawing, hover and click, without altering Tab.own() globally.
    @Redirect(method="linksLeft",at=@At(value="INVOKE",target=INTEGRATION_OWN))
    private static boolean integration$localLink(Tab tab) {
        return tab.own() || (tab==Tab.MANUAL && PackJournalScreen.megaAvailable());
    }
    @Redirect(method={INTEGRATION_HEADER,"click"},at=@At(value="INVOKE",target=INTEGRATION_OWN),require=3)
    private boolean integration$localTab(Tab tab) {
        return tab.own() || (tab==Tab.MANUAL && PackJournalScreen.megaAvailable());
    }

    // The four-argument header builds two Tab[] literals in opposite orders.
    // Filter both after initialization, before the hit-test and draw loops consume them.
    @Definition(id="Tab",type=Tab.class)
    @Expression("new Tab[]{?, ?, ?}")
    @ModifyExpressionValue(method=INTEGRATION_HEADER,at=@At("MIXINEXTRAS:EXPRESSION"),require=2,allow=2)
    private Tab[] integration$pathTabs(Tab[] tabs) {
        if (!PackJournalScreen.active()) return tabs;
        if (!PackJournalScreen.megaAvailable()) return new Tab[]{Tab.PATH};
        return tabs[0]==Tab.PATH ? new Tab[]{Tab.PATH,Tab.MANUAL} : new Tab[]{Tab.MANUAL,Tab.PATH};
    }

    @ModifyConstant(method=INTEGRATION_HEADER,constant=@Constant(stringValue="item.unbound.star_journal"))
    private String integration$title(String key) {
        return PackJournalScreen.active() ? "item.unbound_integration.unbound_journal" : key;
    }
    @Redirect(method=INTEGRATION_HEADER,at=@At(value="FIELD",target="Lme/moltea/unbound/progress/Guide;NODES:Ljava/util/List;"),require=2)
    private List<GuideNode> integration$count() {
        return PackJournalScreen.megaActive() ? List.of() : PackJournalScreen.nodes();
    }

    @ModifyExpressionValue(method=INTEGRATION_HEADER,at=@At(value="INVOKE",target="Ljava/util/stream/Stream;count()J"))
    private long integration$wonders(long count) {
        return PackJournalScreen.megaActive() ? PackJournalScreen.current().wondersCompleted() : count;
    }
    // Only the first size() reads Guide.NODES. The second iterates the header links.
    @ModifyExpressionValue(method=INTEGRATION_HEADER,at=@At(value="INVOKE",target="Ljava/util/List;size()I",ordinal=0))
    private int integration$wonderTotal(int count) {
        return PackJournalScreen.megaActive() ? PackJournalScreen.current().wondersTotal() : count;
    }
    @ModifyExpressionValue(method=INTEGRATION_HEADER,at=@At(value="INVOKE",
            target="Lme/moltea/unbound/client/gui/Texts;guide(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent integration$wonderLabel(MutableComponent label) {
        return PackJournalScreen.megaActive() ? Component.translatable("mega.unbound_integration.wonders") : label;
    }

    @ModifyArg(method=INTEGRATION_HEADER,at=@At(value="INVOKE",
            target="Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"))
    private Predicate<GuideNode> integration$achieved(Predicate<GuideNode> nativeFilter) {
        return PackJournalScreen.progressFilter(nativeFilter);
    }

    // Translucent Starfield nebula sprites draw via blitSprite with defaultBlendFunc(ONE, ZERO for alpha),
    // which overwrites destination alpha < 1.0 in MetalUpscaler DLSS FrameGen's HudTarget and lets the 3D
    // Minecraft world bleed straight through the nebula silhouettes. Restore alpha=1.0 without touching RGB.
    @Inject(method="background",at=@At("RETURN"))
    private void integration$sealBackgroundAlpha(GuiGraphics g,float fade,float px,float py,float time,CallbackInfo ci) {
        if (Quality.consoleBlur() || view==null) return;
        integration$sealAlpha(g,0,0,view.width(),view.height());
    }

    @Inject(method="stars",at=@At("RETURN"))
    private void integration$sealStarsAlpha(GuiGraphics g,JournalFrame.Rect rect,float px,float py,float time,float fade,CallbackInfo ci) {
        if (Quality.consoleBlur() || rect==null) return;
        integration$sealAlpha(g,rect.x(),rect.y(),rect.right(),rect.bottom());
    }

    @Unique
    private static void integration$sealAlpha(GuiGraphics g,int x,int y,int right,int bottom) {
        g.flush();
        RenderSystem.colorMask(false,false,false,true);
        try {
            g.fill(RenderType.guiOverlay(),x,y,right,bottom,0xFF000000);
            g.flush();
        } finally {
            RenderSystem.colorMask(true,true,true,true);
        }
    }
}
