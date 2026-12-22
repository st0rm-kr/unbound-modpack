package dev.modmind.pocketbosses.api;

import net.minecraft.world.item.ItemStack;

public interface IPetEquipmentItem {
    PetStatModifier modifier(ItemStack stack, PetEquipmentSlot slot);
}
