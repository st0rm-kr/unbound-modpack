package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.client.PackJournalScreen;
import me.moltea.unbound.progress.GuideNode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import java.util.List;

@Mixin(targets="me.moltea.unbound.client.gui.JournalSearch$Result",remap=false)
abstract class JournalResultMixin {
    @Redirect(method="firstIn",at=@At(value="FIELD",target="Lme/moltea/unbound/progress/Guide;NODES:Ljava/util/List;"))
    private List<GuideNode> integration$chapterHit() { return PackJournalScreen.nodes(); }
}
