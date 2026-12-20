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
    private static final String BACKPACK_GRANTED = PackJournal.PREFIX + "starter_backpack_granted";
    private static final ResourceLocation STARTER_BACKPACK = ResourceLocation.parse("sophisticatedbackpacks:backpack");

    static void grant(ServerPlayer player) {
        var inventory = player.getInventory();
        var journal = BuiltInRegistries.ITEM.get(ResourceLocation.parse(PackJournal.ITEM));
        if (claim(player.getPersistentData(), () -> {
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (inventory.getItem(slot).is(journal)) return true;
            }
            return false;
        })) {
            var stack = new ItemStack(journal, 1);
            if (!inventory.add(stack)) player.drop(stack, false);
        }

        grantStarterBackpack(player);
    }

    private static void grantStarterBackpack(ServerPlayer player) {
        if (!BuiltInRegistries.ITEM.containsKey(STARTER_BACKPACK)) return;
        var root = player.getPersistentData();
        var persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(BACKPACK_GRANTED)) return;
        persisted.putBoolean(BACKPACK_GRANTED, true);
        root.put(Player.PERSISTED_NBT_TAG, persisted);

        var backpack = BuiltInRegistries.ITEM.get(STARTER_BACKPACK);
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(backpack)) return;
        }
        var stack = new ItemStack(backpack, 1);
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
