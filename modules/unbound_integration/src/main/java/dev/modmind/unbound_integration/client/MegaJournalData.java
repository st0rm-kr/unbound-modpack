package dev.modmind.unbound_integration.client;

import dev.modmind.unbound_mega_api.journal.MegaJournalProvider;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.*;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** Selection is a stable id, never an index in a previous server snapshot. */
final class MegaJournalData {
    private MegaJournalSnapshot last = MegaJournalSnapshot.empty();
    private List<Entry> entries = List.of();
    private Entry selected;
    private int completed;

    static MegaJournalSnapshot read() {
        return MegaJournalProvider.current().map(MegaJournalProvider::snapshot).orElseGet(MegaJournalSnapshot::empty);
    }

    static boolean complete(Entry entry) {
        return entry.unlocked() && entry.totalStages()>0 && entry.currentStage()==entry.totalStages();
    }

    static List<Material> missing(Entry entry) {
        return entry.missing().stream().filter(m -> m.count()>0).toList();
    }

    static List<Contributor> top(Entry entry) {
        return entry.contributors().stream().sorted(Comparator.comparingLong(Contributor::score).reversed())
                .limit(5).toList();
    }

    // Preserve the provider's category order and its tie breaks within each category.
    boolean update(MegaJournalSnapshot next) {
        if (next.equals(last)) return false;
        last=next;
        var groups=new LinkedHashMap<String,List<Entry>>();
        for (var entry : next.entries()) groups.computeIfAbsent(entry.category(),k -> new ArrayList<>()).add(entry);
        entries=groups.values().stream().flatMap(group -> group.stream().sorted(Comparator.comparingInt(Entry::order))).toList();
        completed=(int)entries.stream().filter(MegaJournalData::complete).count();
        ResourceLocation before=selected==null ? null : selected.id();
        selected=entries.stream().filter(e -> e.id().equals(before)).findFirst()
                .orElse(entries.isEmpty() ? null : entries.getFirst());
        return !Objects.equals(before,selected==null ? null : selected.id());
    }

    List<Entry> entries() { return entries; }
    Entry selected() { return selected; }
    int completed() { return completed; }
    void select(Entry entry) { selected=entry; }
}
