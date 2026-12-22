package dev.modmind.pocketbosses.api;

import java.util.Optional;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;

public interface IPetFoodRegistry {
    void register(Item item, PetFoodSpec spec);
    void register(TagKey<Item> tag, PetFoodSpec spec);
    Optional<PetFoodSpec> find(ItemStack stack);
}
