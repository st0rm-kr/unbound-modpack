package dev.modmind.unbound_mega.core.journal;

import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;

/** Packet target contains no references to physical client classes. */
public final class JournalCache {
    private static volatile MegaJournalSnapshot current = MegaJournalSnapshot.empty();

    private JournalCache() {}

    public static MegaJournalSnapshot snapshot() { return current; }
    static void accept(MegaJournalSnapshot snapshot) { current = snapshot; }
    public static void clear() { current = MegaJournalSnapshot.empty(); }
}
