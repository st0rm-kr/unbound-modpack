package dev.modmind.unbound_integration.client;

final class GuideLayout {
    private GuideLayout() {}

    record Box(int x, int y, int w, int h) {
        int right() { return x + w; }
        int bottom() { return y + h; }
        int cx() { return x + w / 2; }
        int cy() { return y + h / 2; }
    }

    static int hudWidth(int screenWidth, int goalWidth, int countWidth) {
        int preferred = Math.clamp(Math.max(screenWidth/3,goalWidth+13),136,204);
        return Math.min(screenWidth-12,Math.max(preferred,countWidth+13));
    }
}
