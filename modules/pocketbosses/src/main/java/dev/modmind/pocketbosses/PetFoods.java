package dev.modmind.pocketbosses;

import java.util.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.effect.MobEffects;
import dev.modmind.pocketbosses.api.*;

public final class PetFoods implements IPetFoodRegistry {
    public static final PetFoods INSTANCE = new PetFoods();
    private final Map<Item,PetFoodSpec> foods = new HashMap<>();
    private final Map<TagKey<Item>,PetFoodSpec> tags = new LinkedHashMap<>();
    public void register(Item item,PetFoodSpec food) { foods.put(item,food); }
    public void register(TagKey<Item> tag,PetFoodSpec food) { tags.put(tag,food); }
    public Optional<PetFoodSpec> find(ItemStack stack) {
        if (foods.containsKey(stack.getItem())) return Optional.of(foods.get(stack.getItem()));
        return tags.entrySet().stream().filter(e -> stack.is(e.getKey())).map(Map.Entry::getValue).findFirst();
    }
    public void defaults() {
        for (var meat: List.of(Items.COOKED_BEEF,Items.COOKED_CHICKEN,Items.COOKED_PORKCHOP,Items.COOKED_MUTTON,
                Items.COOKED_RABBIT,Items.COOKED_COD,Items.COOKED_SALMON)) register(meat,new PetFoodSpec(5,4,2));
        register(Items.GOLDEN_APPLE,new PetFoodSpec(12,18,6,100,Optional.of(MobEffects.REGENERATION)));
        register(Items.ENCHANTED_GOLDEN_APPLE,new PetFoodSpec(50,80,25,600,Optional.of(MobEffects.DAMAGE_RESISTANCE)));
        register(Items.CHORUS_FRUIT,new PetFoodSpec(6,8,3));
        register(Items.BLAZE_POWDER,new PetFoodSpec(4,6,2,200,Optional.of(MobEffects.FIRE_RESISTANCE)));
        register(Items.PACKED_ICE,new PetFoodSpec(4,6,2,200,Optional.of(MobEffects.MOVEMENT_SPEED)));
    }
}
