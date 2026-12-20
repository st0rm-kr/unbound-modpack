package dev.modmind.unbound_integration.client;

import net.neoforged.fml.ModList;

/** The required journal and HUD must load even when the optional API is absent. */
final class MegaJournalAccess {
    private MegaJournalAccess() {}

    static boolean available() {
        return hasProvider(ModList.get().isLoaded("unbound_mega_api"));
    }

    static boolean hasProvider(boolean loaded) {
        return loaded && MegaJournalView.present();
    }
}
