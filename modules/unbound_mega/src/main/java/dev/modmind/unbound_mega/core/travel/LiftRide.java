package dev.modmind.unbound_mega.core.travel;

public final class LiftRide {
    public enum State { MOVING, ARRIVED, CANCELLED }
    public static final int DURATION = 96;
    public static final int RISE = 184;

    public static double position(double floor,double elapsed,boolean ascending) {
        return floor + height(Math.max(0,Math.min(DURATION,elapsed)),ascending) - (ascending ? 0 : RISE);
    }

    public static double height(double elapsed, boolean ascending) {
        double t = Math.clamp(elapsed / DURATION, 0.0, 1.0);
        if (!ascending) t = 1-t;
        return RISE*t*t;
    }

    public static boolean needsRescue(boolean marked, boolean tracked, boolean reconnect) {
        return marked && (reconnect || !tracked);
    }
    private int remaining = DURATION;
    private State state = State.MOVING;

    public State step(boolean valid) {
        if (state != State.MOVING) return state;
        if (!valid) state = State.CANCELLED;
        else if (--remaining == 0) state = State.ARRIVED;
        return state;
    }

    public int remaining() { return remaining; }
}
