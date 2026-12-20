package dev.modmind.unbound_mega.machine;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.energy.IEnergyStorage;
import static dev.modmind.unbound_mega.machine.Machines.Role.STELLAR_FORGE_CORE;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

final class PortBuffers implements IItemHandler, ForgeProcess.Port {
    static final int SLOTS = 27;
    static final int CAPACITY = 32000;
    static final int ENERGY_CAPACITY = 10_000_000;
    private final MachineEntity owner;
    final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override protected void onContentsChanged(int slot) { owner.setChanged(); }
    };
    final FluidTank tank = new FluidTank(CAPACITY) {
        @Override protected void onContentsChanged() { owner.setChanged(); }
    };
    final EnergyStorage power;

    PortBuffers(MachineEntity machine) {
        owner = machine;
        power = storage(machine.role == Machines.Role.MASS_LAUNCHER ? ENERGY_CAPACITY : 1_000_000);
    }

    private EnergyStorage storage(int capacity) {
        return new EnergyStorage(capacity) {
            @Override public int receiveEnergy(int amount, boolean simulate) {
                int moved = super.receiveEnergy(Math.max(0, amount), simulate);
                if (!simulate && moved > 0) owner.setChanged();
                return moved;
            }

            @Override public int extractEnergy(int amount, boolean simulate) {
                int moved = super.extractEnergy(Math.max(0, amount), simulate);
                if (!simulate && moved > 0) owner.setChanged();
                return moved;
            }
        };
    }

    @Override public int getSlots() { return inventory.getSlots(); }
    @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
    @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
    @Override public ItemStack extractItem(int slot, int count, boolean simulate) {
        if (owner.role == Machines.Role.PLANETARY_LOGISTICS_PAD && !owner.mode().externalExtract()) return ItemStack.EMPTY;
        if (owner.role == STELLAR_FORGE_CORE && !ForgeProcess.output(slot)) return ItemStack.EMPTY;
        return inventory.extractItem(slot, count, simulate);
    }

    int stored(ItemStack stack) {
        int count = 0;
        for (int slot = 0; slot < getSlots(); slot++) {
            var other = getStackInSlot(slot);
            if (ItemStack.isSameItem(stack, other)) count += other.getCount();
        }
        return count;
    }

    private long room(ItemStack stack) {
        return switch (owner.role) {
            case STELLAR_FORGE_CORE -> {
                var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                boolean allowed = ForgeProcess.RECIPES.stream().anyMatch(r -> r.ingredients().stream()
                        .anyMatch(i -> i.id().equals(id)) && r.available(this::exists));
                yield allowed ? stack.getMaxStackSize() - count(id) : 0;
            }
            case MASS_LAUNCHER -> owner.deficit(stack) - stored(stack);
            case ORBITAL_DROP_SENDER -> owner.project() == null ? 0 : Integer.MAX_VALUE;
            case PLANETARY_LOGISTICS_PAD -> owner.mode().externalInsert() ? Integer.MAX_VALUE : 0;
            default -> 0;
        };
    }

    @Override public boolean isItemValid(int slot, ItemStack stack) { 
        return (owner.role != STELLAR_FORGE_CORE || ForgeProcess.input(slot)) && room(stack) > 0;
    }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (owner.role == STELLAR_FORGE_CORE && !ForgeProcess.input(slot)) return stack;
        int allowed = (int) Math.min(stack.getCount(), room(stack));
        if (allowed <= 0) return stack;
        int left = inventory.insertItem(slot, stack.copyWithCount(allowed), simulate).getCount();
        return stack.copyWithCount(stack.getCount() - allowed + left);
    }

    final IEnergyStorage inputOnly = new IEnergyStorage() {
        public int receiveEnergy(int fe, boolean simulate) { return power.receiveEnergy(fe, simulate); }
        public int extractEnergy(int fe, boolean simulate) { return 0; }
        public int getEnergyStored() { return power.getEnergyStored(); }
        public int getMaxEnergyStored() { return power.getMaxEnergyStored(); }
        public boolean canExtract() { return false; }
        public boolean canReceive() { return true; }
    };

    @Override public boolean exists(ResourceLocation id) { return ForgeProcess.registered(id); }
    @Override public int matching(int slot, ResourceLocation id) {
        var stack = inventory.getStackInSlot(slot);
        return !stack.isEmpty() && id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())) ? stack.getCount() : 0;
    }
    @Override public void consume(int slot, int count) { inventory.extractItem(slot, count, false); }
    @Override public boolean fits(ResourceLocation result) {
        return BuiltInRegistries.ITEM.getOptional(result)
                .map(item -> inventory.insertItem(ForgeProcess.OUTPUT, new ItemStack(item), true).isEmpty()).orElse(false);
    }
    @Override public boolean pay(int fe) {
        return power.getEnergyStored() >= fe && power.extractEnergy(fe, false) == fe;
    }
    @Override public void produce(ResourceLocation result) {
        inventory.insertItem(ForgeProcess.OUTPUT, new ItemStack(BuiltInRegistries.ITEM.getOptional(result).orElseThrow()), false);
        owner.pulse();
    }

    boolean offer(ItemStack stack) {
        if (!ItemHandlerHelper.insertItemStacked(inventory, stack, true).isEmpty()) return false;
        return ItemHandlerHelper.insertItemStacked(inventory, stack, false).isEmpty();
    }

    void save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.put("inventory", inventory.serializeNBT(lookup));
        tag.put("power", power.serializeNBT(lookup));
        tag.put("tank", tank.writeToNBT(lookup, new CompoundTag()));
    }

    void load(CompoundTag tag, HolderLookup.Provider lookup) {
        if (tag.contains("inventory")) {
            var saved = tag.getCompound("inventory").copy();
            if (owner.role == STELLAR_FORGE_CORE && saved.getInt("Size")==12) {
                for (var value : saved.getList("Items",10)) {
                    var item = (CompoundTag)value;
                    if (item.getInt("Slot")==11) item.putInt("Slot",ForgeProcess.OUTPUT);
                }
            }
            saved.putInt("Size", SLOTS);
            inventory.deserializeNBT(lookup, saved);
        }
        if (tag.contains("power")) power.deserializeNBT(lookup, tag.get("power"));
        if (tag.contains("tank")) tank.readFromNBT(lookup, tag.getCompound("tank"));
    }
}
