package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.PackJournal;
import me.moltea.unbound.progress.Guide;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import java.util.List;

/** In 0.18.2 the chapter constructor locks, sizes and appends to ALL. Divert all three
 * reads together only while constructing our private chapters, including their ordinals. */
@Mixin(value=Guide.Chapter.class, remap=false)
abstract class JournalChapterMixin {
    @Shadow @Final private static List<Guide.Chapter> ALL;
    @Shadow @Final private String namespace;

    @Redirect(method="<init>(Ljava/lang/String;Ljava/lang/String;Ljava/util/function/Supplier;)V",
            at=@At(value="FIELD",target="Lme/moltea/unbound/progress/Guide$Chapter;ALL:Ljava/util/List;"),require=3)
    private List<Guide.Chapter> integration$destination() {
        return PackJournal.chapterDestination(namespace,ALL);
    }
}
