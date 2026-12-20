package dev.modmind.unbound_integration.client;

/**
 * Tracks whether a Hands-On 3D recipe book is currently open on the left side of the station screen,
 * so the left JEI Bookmark Overlay automatically yields space while the 3D book is open and
 * reappears immediately when the book is closed.
 */
public final class HandsOnBookState {
    private static volatile long lastOpenAtMs;

    private HandsOnBookState() {}

    public static void reportOpen() {
        lastOpenAtMs = System.currentTimeMillis();
    }

    public static boolean isBookOpen() {
        return (System.currentTimeMillis() - lastOpenAtMs) < 120L;
    }
}
