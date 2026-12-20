package dev.modmind.unbound_integration.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.modmind.unbound_integration.PackJournal;
import dev.modmind.unbound_integration.client.JournalCard;
import dev.modmind.unbound_integration.client.PackJournalScreen;
import me.moltea.unbound.client.gui.JournalSearch;
import me.moltea.unbound.client.gui.Texts;
import me.moltea.unbound.progress.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;
import java.util.function.ToIntFunction;

@Mixin(value=JournalSearch.class,remap=false)
abstract class JournalSearchMixin {
    @Unique private static final String INTEGRATION_SEARCH="Lme/moltea/unbound/client/gui/JournalSearch;";
    @Shadow private static List<?> index;

    @Redirect(method={"find","index"},at=@At(value="FIELD",target="Lme/moltea/unbound/progress/Guide;NODES:Ljava/util/List;"),require=5)
    private static List<GuideNode> integration$nodes() { return PackJournalScreen.nodes(); }

    // Both match lists use this comparator. Keep indices relative to the searched book.
    @ModifyArg(method="find",at=@At(value="INVOKE",
            target="Ljava/util/Comparator;comparingInt(Ljava/util/function/ToIntFunction;)Ljava/util/Comparator;"))
    private static ToIntFunction<Integer> integration$chapterOrder(ToIntFunction<Integer> original) {
        return PackJournalScreen.active() ? i -> PackJournal.book().nodes.get(i).chapter().ordinal() : original;
    }

    @Redirect(method="find",at=@At(value="INVOKE",target="Lme/moltea/unbound/progress/Guide$Chapter;values()[Lme/moltea/unbound/progress/Guide$Chapter;"))
    private static Guide.Chapter[] integration$chapters() {
        return PackJournalScreen.active() ? PackJournal.book().chapters.toArray(Guide.Chapter[]::new) : Guide.Chapter.values();
    }

    // Keep Unbound's folding, pinyin matching, exact-hit priority and stepping. Its index
    // is otherwise global and keyed only by language and size, even when both books have 143 nodes.
    @Inject(method="index",at=@At("HEAD"),cancellable=true)
    private static void integration$cached(CallbackInfoReturnable<List<?>> cir) {
        var screen=PackJournalScreen.current();
        if (screen!=null && screen.searchIndex!=null) cir.setReturnValue(screen.searchIndex);
    }

    @Redirect(method="index",at=@At(value="FIELD",opcode=178,target=INTEGRATION_SEARCH+"index:Ljava/util/List;"))
    private static List<?> integration$read() { return PackJournalScreen.active() ? null : index; }

    @Redirect(method="index",at=@At(value="FIELD",opcode=179,target=INTEGRATION_SEARCH+"index:Ljava/util/List;"))
    private static void integration$write(List<?> value) {
        if (PackJournalScreen.active()) PackJournalScreen.current().searchIndex=value;
        else index=value;
    }

    @WrapWithCondition(method="index",at=@At(value="FIELD",opcode=179,target=INTEGRATION_SEARCH+"indexLanguage:Ljava/lang/String;"))
    private static boolean integration$language(String value) { return !PackJournalScreen.active(); }

    @WrapWithCondition(method="index",at=@At(value="FIELD",opcode=179,target=INTEGRATION_SEARCH+"words:I"))
    private static boolean integration$words(int value) { return !PackJournalScreen.active(); }

    @WrapWithCondition(method="index",at=@At(value="FIELD",opcode=179,target=INTEGRATION_SEARCH+"builtMillis:J"))
    private static boolean integration$elapsed(long value) { return !PackJournalScreen.active(); }

    @Redirect(method="entry",at=@At(value="INVOKE",target="Lme/moltea/unbound/client/gui/Texts;task(Lme/moltea/unbound/progress/GuideNode;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent integration$goals(GuideNode n) {
        if (!PackJournalScreen.active()) return Texts.task(n);
        var p=JournalCard.get(n.id());
        return Component.literal(p==null ? "" : p.node().description()+" "+JournalCard.objectives(p));
    }

    // A chapter icon is not a recipe goal. Do not add the icon's native recipes to the task index.
    @Redirect(method="entry",at=@At(value="INVOKE",target="Lme/moltea/unbound/progress/GuideNode;item()Ljava/util/function/Supplier;"))
    private static java.util.function.Supplier<?> integration$icon(GuideNode n) {
        return PackJournalScreen.active() ? null : n.item();
    }

    @Redirect(method="find",at=@At(value="INVOKE",target="Lme/moltea/unbound/progress/GuideNode;state(Lme/moltea/unbound/progress/Progress;)Lme/moltea/unbound/progress/GuideNode$State;"))
    private static GuideNode.State integration$state(GuideNode node,Progress progress) {
        if (!PackJournalScreen.active()) return node.state(progress);
        var state=JournalCard.state(node.id());
        PackJournalScreen.current().hiddenHit=state==GuideNode.State.HIDDEN;
        return state==GuideNode.State.LOCKED ? GuideNode.State.AVAILABLE : state;
    }

    @Inject(method="matches",at=@At("HEAD"),cancellable=true)
    private static void integration$hidden(CallbackInfoReturnable<Boolean> cir) {
        if (PackJournalScreen.active() && PackJournalScreen.current().hiddenHit) cir.setReturnValue(false);
    }
}
