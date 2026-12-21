package dev.modmind.pocketbosses.api;

import com.mojang.serialization.Codec;
import java.util.*;
import net.minecraft.world.item.ItemStack;

/** Copy on read and write. Empty slots retain their position on the wire and on disk. */
public final class PetEquipmentInventory {
    public static final Codec<PetEquipmentInventory> CODEC = ItemStack.OPTIONAL_CODEC.listOf(3,3)
        .xmap(PetEquipmentInventory::new,inv -> inv.items);
    public static final PetEquipmentInventory EMPTY = new PetEquipmentInventory(Collections.nCopies(3,ItemStack.EMPTY));
    private final List<ItemStack> items;
    private PetEquipmentInventory(List<ItemStack> stacks) {
        items = stacks.stream().map(ItemStack::copy).toList();
    }
    public ItemStack get(PetEquipmentSlot slot) { return items.get(slot.ordinal()).copy(); }
    public PetEquipmentInventory with(PetEquipmentSlot slot, ItemStack item) {
        var next = new ArrayList<>(items);
        next.set(slot.ordinal(),item);
        return new PetEquipmentInventory(next);
    }
    public PetStatModifier modifiers() {
        var result = PetStatModifier.NONE;
        for (var slot: PetEquipmentSlot.values()) {
            var stack = get(slot);
            if (stack.getItem() instanceof IPetEquipmentItem gear) result = result.combine(gear.modifier(stack,slot));
        }
        return result;
    }
    @Override public boolean equals(Object obj) {
        if (!(obj instanceof PetEquipmentInventory gear)) return false;
        for (int i=0;i<3;i++) if (!ItemStack.matches(items.get(i),gear.items.get(i))) return false;
        return true;
    }
    @Override public int hashCode() { return ItemStack.hashStackList(items); }
}
