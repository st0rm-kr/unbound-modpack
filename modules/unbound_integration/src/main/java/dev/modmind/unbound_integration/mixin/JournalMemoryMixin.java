package dev.modmind.unbound_integration.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.modmind.unbound_integration.client.PackJournalScreen;
import me.moltea.unbound.client.gui.JournalScreen;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0.18.2 keeps both per-world JournalMemory and process-wide static view state. */
@Mixin(value=JournalScreen.class,remap=false)
abstract class JournalMemoryMixin {
    @Unique private static final String INTEGRATION_SCREEN="Lme/moltea/unbound/client/gui/JournalScreen;";
    @Shadow private float cameraX,cameraY,targetX,targetY,zoom,fullRaw;
    @Shadow private int zoomLevel;
    @Shadow private boolean fullTarget,restored;
    @Shadow private static boolean panned;

    @Inject(method={"restore","remember"},at=@At("HEAD"),cancellable=true)
    private void integration$privateMemory(CallbackInfo ci) {
        if ((Object)this instanceof PackJournalScreen) ci.cancel();
    }

    @Inject(method="<init>",at=@At("RETURN"))
    private void integration$defaults(CallbackInfo ci) {
        if (!((Object)this instanceof PackJournalScreen)) return;
        cameraX=cameraY=targetX=targetY=Float.NaN;
        fullTarget=false;
        fullRaw=0;
        zoomLevel=1;
        zoom=1;
        restored=true;
    }

    @WrapWithCondition(method={"show","focusSearch"},at=@At(value="FIELD",opcode=179,
            target=INTEGRATION_SCREEN+"lastTab:Lme/moltea/unbound/client/gui/JournalScreen$Tab;"),require=2)
    private boolean integration$tab(@Coerce Object tab) { return !((Object)this instanceof PackJournalScreen); }

    @WrapWithCondition(method={"removed","toggleFull"},at=@At(value="FIELD",opcode=179,
            target=INTEGRATION_SCREEN+"lastFull:Z"),require=2)
    private boolean integration$full(boolean value) { return !((Object)this instanceof PackJournalScreen); }

    @WrapWithCondition(method="moveCamera",at={@At(value="FIELD",opcode=179,target=INTEGRATION_SCREEN+"lastCameraX:F"),
            @At(value="FIELD",opcode=179,target=INTEGRATION_SCREEN+"lastCameraY:F")},require=2)
    private boolean integration$camera(float value) { return !PackJournalScreen.active(); }

    @WrapWithCondition(method="moveCamera",at=@At(value="FIELD",opcode=179,target=INTEGRATION_SCREEN+"lastZoom:I"))
    private boolean integration$zoom(int value) { return !PackJournalScreen.active(); }

    @WrapWithCondition(method="refresh",at=@At(value="FIELD",opcode=179,target=INTEGRATION_SCREEN+"lastGoal:Ljava/lang/String;"))
    private boolean integration$goal(String value) { return !PackJournalScreen.active(); }

    @Redirect(method="mouseDragged",at=@At(value="FIELD",opcode=179,target=INTEGRATION_SCREEN+"panned:Z"))
    private void integration$drag(boolean value) {
        if (PackJournalScreen.active()) PackJournalScreen.current().panned=value;
        else panned=value;
    }

    @Redirect(method="drawHint",at=@At(value="FIELD",opcode=178,target=INTEGRATION_SCREEN+"panned:Z"))
    private boolean integration$hint() { return PackJournalScreen.active() ? PackJournalScreen.current().panned : panned; }
}
