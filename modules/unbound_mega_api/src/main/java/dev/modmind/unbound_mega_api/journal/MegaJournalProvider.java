package dev.modmind.unbound_mega_api.journal;

import java.util.Objects;
import java.util.Optional;

/** One process-wide supplier of read-only snapshots. Registration replaces the previous supplier. */
@FunctionalInterface
public interface MegaJournalProvider {
    static void register(MegaJournalProvider p) {
        JournalSlot.provider = Objects.requireNonNull(p, "provider");
    }

    static Optional<MegaJournalProvider> current() {
        return Optional.ofNullable(JournalSlot.provider);
    }

    static boolean isPresent() {
        return JournalSlot.provider != null;
    }

    MegaJournalSnapshot snapshot();
}

final class JournalSlot {
    private JournalSlot() {}
    static volatile MegaJournalProvider provider;
}
