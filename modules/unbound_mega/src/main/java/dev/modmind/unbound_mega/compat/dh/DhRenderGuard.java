package dev.modmind.unbound_mega.compat.dh;

/**
 * Legacy Distant Horizons hook kept as a zero-dependency stub now that Voxy (guarded by
 * {@link VoxyRenderGuard}) replaces Distant Horizons in the modpack.
 */
public final class DhRenderGuard {
    private DhRenderGuard() {}

    public static void install() {
        // Distant Horizons removed in favor of Voxy; VoxyRenderGuard handles LOD suppression.
    }
}
