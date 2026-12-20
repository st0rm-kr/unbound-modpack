package dev.modmind.unbound_equipment.client.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=Slot.class, remap=false)
public interface SlotPosition {
    @Mutable @Accessor("x") void unboundEquipment$setX(int x);
    @Mutable @Accessor("y") void unboundEquipment$setY(int y);
}
