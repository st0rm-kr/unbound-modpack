package dev.modmind.unbound_integration.compat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Fallback edibility and nutrition profiles for Cuisine Delight dishes crafted
 * outside its own skillet (e.g. via Kaleidoscope Cookery wok or creative/JEI).
 */
public final class CuisineDelightFoodHelper {
    private static final ResourceLocation COOKED_DATA_ID =
            ResourceLocation.fromNamespaceAndPath("cuisinedelight", "cooked_food_data");
    private static final ResourceLocation DISPLAY_DATA_ID =
            ResourceLocation.fromNamespaceAndPath("cuisinedelight", "display");
    private static final ResourceLocation NOURISHMENT_ID =
            ResourceLocation.fromNamespaceAndPath("farmersdelight", "nourishment");
    private static final ResourceLocation COMFORT_ID =
            ResourceLocation.fromNamespaceAndPath("farmersdelight", "comfort");

    private static final Map<String, FoodProperties> FALLBACK_CACHE = new ConcurrentHashMap<>();

    private CuisineDelightFoodHelper() {}

    public static boolean hasCookedFoodData(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(COOKED_DATA_ID);
        return type != null && stack.has(type);
    }

    public static boolean hasDisplayData(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(DISPLAY_DATA_ID);
        return type != null && stack.has(type);
    }

    public static FoodProperties getFallbackFood(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = key != null ? key.getPath() : "default";
        return FALLBACK_CACHE.computeIfAbsent(path, CuisineDelightFoodHelper::buildFallbackFood);
    }

    private static FoodProperties buildFallbackFood(String path) {
        int nutrition = 10;
        float saturation = 0.8f;
        int buffTicks = 3600;
        boolean comfort = false;

        switch (path) {
            case "mixed_fried_rice", "mixed_pasta", "meat_with_seafood" -> {
                nutrition = 13;
                saturation = 0.85f;
                buffTicks = 6000;
            }
            case "meat_platter", "meat_pasta", "seafood_pasta", "ham_fried_rice",
                    "meat_fried_rice", "seafood_fried_rice", "seafood_platter" -> {
                nutrition = 12;
                saturation = 0.85f;
                buffTicks = 4800;
            }
            case "meat_with_vegetables", "seafood_with_vegetables", "fried_meat_and_melon",
                    "scrambled_egg_and_tomato" -> {
                nutrition = 11;
                saturation = 0.8f;
                buffTicks = 3600;
                comfort = true;
            }
            case "fried_rice", "fried_pasta", "vegetable_fried_rice", "vegetable_pasta" -> {
                nutrition = 10;
                saturation = 0.8f;
                buffTicks = 3600;
            }
            case "vegetable_platter", "fried_mushroom" -> {
                nutrition = 8;
                saturation = 0.75f;
                buffTicks = 2400;
                comfort = true;
            }
            case "suspicious_mix" -> {
                nutrition = 8;
                saturation = 0.65f;
                buffTicks = 1200;
            }
            case "fried_egg" -> {
                nutrition = 5;
                saturation = 0.6f;
                buffTicks = 0;
            }
            default -> {
                nutrition = 10;
                saturation = 0.8f;
                buffTicks = 3600;
            }
        }

        FoodProperties.Builder builder = new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation)
                .alwaysEdible();

        if (buffTicks > 0) {
            final int duration = buffTicks;
            ResourceLocation effectId = comfort ? COMFORT_ID : NOURISHMENT_ID;
            Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT.getHolder(effectId).orElse(null);
            if (holder != null) {
                builder.effect(() -> new MobEffectInstance(holder, duration, 0), 1.0f);
            }
        }

        return builder.build();
    }

    public static ItemStack finishFallbackEating(Item item, ItemStack stack, Level level, LivingEntity entity) {
        FoodProperties food = getFallbackFood(stack);
        boolean creative = entity instanceof Player player && player.hasInfiniteMaterials();
        ItemStack remainder = item.getCraftingRemainingItem(stack);
        ItemStack afterEat = entity.eat(level, stack, food);
        if (!creative && !remainder.isEmpty()) {
            if (afterEat.isEmpty()) {
                return remainder;
            }
            if (entity instanceof Player player) {
                player.getInventory().placeItemBackInInventory(remainder);
            }
        }
        return afterEat;
    }

    public static Component wokCookedTooltip() {
        return Component.literal("✦ 炒锅烹制 · 可直接食用").withStyle(ChatFormatting.GOLD);
    }
}
