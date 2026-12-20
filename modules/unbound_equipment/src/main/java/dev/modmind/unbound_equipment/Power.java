package dev.modmind.unbound_equipment;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;
import java.util.function.*;

public final class Power implements IEnergyStorage {
    public static final int SUIT=10_000_000, TOOL=200_000, BUFFER=20_000_000;
    private final int capacity;
    private final IntSupplier read;
    private final IntConsumer write;
    public Power(int capacity, IntSupplier read, IntConsumer write) {
        this.capacity=capacity;
        this.read=read;
        this.write=write;
    }
    static final Power PERPETUAL=new Power(SUIT,()->SUIT,ignored->{});
    public static Power of(ItemStack stack) {
        if(stack.getItem() instanceof PowerArmor) return PERPETUAL;
        return new Power(stack.is(ModMindEntry.item(Regulator.ID)) ? 1000 : stack.is(ModMindEntry.SCANNER.get()) ? TOOL : SUIT,
            ()->stack.getOrDefault(ModMindEntry.ENERGY.get(),0), n->stack.set(ModMindEntry.ENERGY.get(),n));
    }
    public int getEnergyStored(){ return Math.clamp(read.getAsInt(),0,capacity); }
    public int getMaxEnergyStored(){ return capacity; }
    public boolean canExtract(){ return true; }
    public boolean canReceive(){ return this!=PERPETUAL; }
    public int receiveEnergy(int request, boolean simulate){
        int old=getEnergyStored(), amount=Math.clamp(request,0,capacity-old);
        if (!simulate && amount>0) write.accept(old+amount);
        return amount;
    }
    public int extractEnergy(int request, boolean simulate){
        int old=getEnergyStored(), amount=Math.clamp(request,0,old);
        if (!simulate && amount>0) write.accept(old-amount);
        return amount;
    }
    public boolean spend(int n){
        return n>0 && getEnergyStored()>=n && extractEnergy(n,false)==n;
    }
    public int supply(Power target,int rate){
        int n=target.receiveEnergy(extractEnergy(rate,true),true);
        return target.receiveEnergy(extractEnergy(n,false),false);
    }
}
