package dev.modmind.unbound_integration;

import java.util.function.BooleanSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

final class StarterJournal {
    private static final String GRANTED = PackJournal.PREFIX + "starter_journal_granted";

    static void grant(ServerPlayer player) {
        var inventory = player.getInventory();
        var journal = BuiltInRegistries.ITEM.get(ResourceLocation.parse(PackJournal.ITEM));
        if (!claim(player.getPersistentData(), () -> {
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (inventory.getItem(slot).is(journal)) return true;
            }
            return false;
        })) return;

        var stack = new ItemStack(journal, 1);
        if (!inventory.add(stack)) player.drop(stack, false);
    }

    static boolean claim(CompoundTag root, BooleanSupplier alreadyOwned) {
        var persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(GRANTED)) return false;
        // Owning a crafted copy also consumes the one-time grant.
        persisted.putBoolean(GRANTED, true);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
        return !alreadyOwned.getAsBoolean();
    }
}
