package dev.modmind.unbound_equipment.compat.unbound;

// Stage coordinates are in physical pixels. Slots and vanilla hit tests use integer GUI units.
record RefitLayout(float left, float top, float scale, int width, int height) {
    int x(float u) { return Math.round(left + u * scale); }
    int y(float v) { return Math.round(top + v * scale); }
    float u(int x) { return (x - left) / scale; }
    float v(int y) { return (y - top) / scale; }
    boolean compact() { return scale < .215f; }
    // Never spread the vanilla 18-unit hit targets apart, even at GUI scale 1.
    static final int PITCH = 18;
    int bagLeft() {
        int start = compact() ? Math.max(x(512), x(1810) - 9*PITCH) : x(930) - 9*PITCH/2;
        return Math.clamp(start, 2, width - 9*PITCH - 2);
    }
    int bagTop() {
        int top = compact() ? Math.max(y(510)+28, y(1024)-4*PITCH) : y(850)-2*PITCH;
        return Math.clamp(top, 98, height - 4*PITCH - 4);
    }
    int slotX(int index) {
        int p = PITCH;
        if (index == 0) return Math.clamp(x(575)-8, 2, width-18);
        if (index <= 6) return compact() ? bagLeft() + (index+2)*p + p/2-8 : x(1410)-8;
        return bagLeft() + (index-7)%9*p + p/2-8;
    }
    int slotY(int index) {
        int p = PITCH;
        if (index == 0) return Math.min(y(432)-8, bagTop()-22);
        if (index <= 6) return compact() ? bagTop()-25 : y(370+(index-1)*112)-8;
        return bagTop() + (index-7)/9*p + p/2-8 + (index>=34 ? 3 : 0);
    }
}
