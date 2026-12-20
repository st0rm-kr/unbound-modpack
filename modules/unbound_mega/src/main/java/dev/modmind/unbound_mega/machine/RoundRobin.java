package dev.modmind.unbound_mega.machine;

import java.util.function.IntPredicate;

public final class RoundRobin {
    private RoundRobin() {}

    public record Result(int next, int sent) {}

    public static Result distribute(int cursor, int receivers, int available, IntPredicate sendOne) {
        if (receivers <= 0) return new Result(0, 0);
        int next = Math.floorMod(cursor, receivers);
        int sent = 0;
        int misses = 0;
        while (sent < available && misses < receivers) {
            if (sendOne.test(next)) {
                sent++;
                misses = 0;
            } else misses++;
            next = (next + 1) % receivers;
        }
        return new Result(next, sent);
    }
}
