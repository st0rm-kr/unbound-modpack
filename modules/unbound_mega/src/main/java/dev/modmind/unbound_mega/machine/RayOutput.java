package dev.modmind.unbound_mega.machine;

import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** One non-accumulating generation budget shared by all push and pull faces. */
public final class RayOutput implements IEnergyStorage {
    private final LongSupplier clock;
    private final IntSupplier supply;
    private java.util.function.IntConsumer delivered = ignored -> {};
    public RayOutput meter(java.util.function.IntConsumer listener) { delivered = listener; return this; }
    private long tick = Long.MIN_VALUE;
    private int spent;

    public RayOutput(LongSupplier clock, IntSupplier supply) {
        this.clock = clock;
        this.supply = supply;
    }

    public static boolean exposed(boolean skylight, int receiverY, int firstFreeY) {
        return skylight && firstFreeY <= receiverY + 1;
    }

    public void push(Function<Direction, IEnergyStorage> neighbor) {
        Direction[] sides = Direction.values();
        int start = Math.floorMod(clock.getAsLong(), sides.length);
        for (int i = 0; i < sides.length && getEnergyStored() > 0; i++) {
            var sink = neighbor.apply(sides[(start + i) % sides.length]);
            if (sink == null || sink == this || !sink.canReceive()) continue;
            // Reserve before calling foreign code, including callbacks into this source.
            int offer = getEnergyStored();
            spent += offer;
            int accepted = Math.clamp(sink.receiveEnergy(offer, false), 0, offer);
            spent -= offer - accepted;
            delivered.accept(accepted);
        }
    }

    @Override public int getEnergyStored() {
        long now = clock.getAsLong();
        if (tick != now) {
            tick = now;
            spent = 0;
        }
        return Math.max(0, getMaxEnergyStored() - spent);
    }
    @Override public int getMaxEnergyStored() { return supply.getAsInt(); }
    @Override public int extractEnergy(int limit, boolean simulate) {
        int amount = Math.clamp(limit, 0, getEnergyStored());
        if (!simulate) { spent += amount; delivered.accept(amount); }
        return amount;
    }
    @Override public int receiveEnergy(int limit, boolean simulate) { return 0; }
    @Override public boolean canExtract() { return true; }
    @Override public boolean canReceive() { return false; }
}
