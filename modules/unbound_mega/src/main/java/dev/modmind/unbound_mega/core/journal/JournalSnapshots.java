package dev.modmind.unbound_mega.core.journal;

import dev.modmind.unbound_mega.core.state.GlobalMegaState;
import dev.modmind.unbound_mega.core.state.MegaInstanceState;
import dev.modmind.unbound_mega.core.state.MegaInstanceState.ContributorRecord;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.*;
import dev.modmind.unbound_mega.core.type.DysonRing;
import dev.modmind.unbound_mega.core.type.StellarForge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class JournalSnapshots {
    private JournalSnapshots() {}

    public static MegaJournalSnapshot create(List<MegastructureDef> definitions, GlobalMegaState state) {
        return create(definitions, state, DysonRing.read(state.view(DysonRing.ID).currentStage(), state), new StellarForge.Reading(false, 0));
    }

    public static MegaJournalSnapshot create(List<MegastructureDef> definitions, GlobalMegaState state, DysonRing.Reading reading, StellarForge.Reading forge) {
        return new MegaJournalSnapshot(definitions.stream().map(def -> entry(def, state.view(def.id()), reading, forge)).toList());
    }

    private static Entry entry(MegastructureDef def, MegaInstanceState state, DysonRing.Reading reading, StellarForge.Reading forge) {
        var journal = def.journal();
        // A temporary data-pack downgrade must not roll back the persisted stage.
        int complete = Math.min(state.currentStage(), def.stages().size());
        List<Material> missing = new ArrayList<>();
        if (complete < def.stages().size()) {
            for (var req : def.stages().get(complete).requirements()) {
                long deficit = req.count() - state.deliveredMaterials().getOrDefault(req.item(), 0L);
                if (deficit > 0) missing.add(new Material(req.item(), deficit));
            }
        }
        var top = state.contributors().values().stream()
                .sorted(Comparator.comparingLong(ContributorRecord::score).reversed().thenComparing(ContributorRecord::name))
                .limit(5).map(c -> new Contributor(c.name(), c.score())).toList();
        return new Entry(def.id(), def.category(), journal.order(), journal.icon(), def.id().getPath().startsWith("project/") ? def.type().toLanguageKey("blueprint") : def.id().toLanguageKey("mega"),
                journal.summaryKey(), def.type().equals(net.minecraft.resources.ResourceLocation.parse("unbound_mega:dyson_ring")) ? reading.journalText()
                        : def.type().equals(StellarForge.ID) ? forge.journalText(complete) : journal.mechanicsKey(), journal.accessKey(), state.unlocked(), complete,
                def.stages().size(), missing, top);
    }
}

