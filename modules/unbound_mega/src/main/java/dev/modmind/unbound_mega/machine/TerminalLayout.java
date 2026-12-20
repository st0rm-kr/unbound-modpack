package dev.modmind.unbound_mega.machine;

public final class TerminalLayout {
    public static final int WIDTH=316, HEIGHT=202, PANEL=176;
    private TerminalLayout() {}
    public static int x(int index) { return 8+18*(index%9); }
    public static int y(int index) {
        if (index<27) return 32+18*(index/9);
        if (index<54) return 116+18*((index-27)/9);
        return 176;
    }
}