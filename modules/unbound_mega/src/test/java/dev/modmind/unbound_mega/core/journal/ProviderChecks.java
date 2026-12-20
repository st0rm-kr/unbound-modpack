package dev.modmind.unbound_mega.core.journal;

import dev.modmind.unbound_mega_api.journal.MegaJournalProvider;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;

public final class ProviderChecks {
    public static boolean session(MegaJournalSnapshot snapshot) {
        MegaJournalProvider.register(JournalCache::snapshot);
        var provider = MegaJournalProvider.current().orElseThrow();
        if (!provider.snapshot().entries().isEmpty()) return false;
        JournalCache.accept(snapshot);
        if (!provider.snapshot().equals(snapshot)) return false;
        JournalCache.clear();
        return provider.snapshot().entries().isEmpty();
    }
}
