package dev.modmind.unbound_mega.orbit;

import dev.modmind.unbound_mega.ModMindEntry;
import net.neoforged.neoforge.energy.EnergyStorage;

public final class Cell extends EnergyStorage {
    private final Runnable dirty;
    public Cell(Runnable dirty) { super(400000,400000,0); this.dirty = dirty; }
    public void restore(int value) { energy = Math.clamp(value,0,capacity); }
    public int receiveEnergy(int amount,boolean simulate) {
        int accepted = super.receiveEnergy(amount,simulate);
        if (!simulate && accepted > 0) dirty.run();
        return accepted;
    }
    public boolean pay(int cost,boolean wireless) {
        if (energy < cost) return wireless && ModMindEntry.ENGINE.state().draw(cost);
        energy -= cost;
        dirty.run();
        return true;
    }
}
