package dev.modmind.unbound_integration.mixin;

import com.mojang.logging.LogUtils;
import dev.modmind.unbound_integration.client.PackJournalScreen;
import dev.modmind.unbound_integration.client.JournalRoutes;
import me.moltea.unbound.client.gui.PathLayout;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;

@Mixin(value=PathLayout.class, remap=false)
abstract class JournalLayoutMixin {
    @Shadow @Final private List<PathLayout.Entry> entries;
    @Shadow @Final private float[] x, y;
    @Shadow @Final private int[] primary, side;
    @Shadow @Final private List<PathLayout.Link> links;
    @Shadow private int reach, conflicts;
    @Shadow private String report;

    @Inject(method="place", at=@At("HEAD"), cancellable=true)
    private void integration$place(CallbackInfo ci) {
        if (!PackJournalScreen.active() || entries.isEmpty() || !dev.modmind.unbound_integration.PackJournal.owns(entries.getFirst().id())) return;
        var result = JournalRoutes.place(entries,x,y,primary,side,links);
        reach = result.reach();
        conflicts = 0;
        report = result.report();
        LogUtils.getLogger().info("[PackJournal] {}",result.report());
        ci.cancel();
    }
}
