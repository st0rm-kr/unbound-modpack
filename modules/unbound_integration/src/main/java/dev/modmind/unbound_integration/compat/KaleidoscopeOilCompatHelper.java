package dev.modmind.unbound_integration.compat;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Bridges Kaleidoscope Cookery's Oil Pot block & automation handler to the
 * unified UNBOUND canonical lard item (butchercraft:lard) and #kaleidoscope_cookery:oil tag.
 */
public final class KaleidoscopeOilCompatHelper {
    private static final ResourceLocation CANONICAL_LARD_ID =
            ResourceLocation.fromNamespaceAndPath("butchercraft", "lard");
    private static final ResourceLocation KC_OIL_ID =
            ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "oil");
    private static final TagKey<Item> KC_OIL_TAG =
            TagKey.create(Registries.ITEM, KC_OIL_ID);
    private static final TagKey<Item> C_LARD_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "foods/lard"));

    private static volatile Method getOilCountMethod;
    private static volatile Method setOilCountMethod;
    private static volatile boolean reflectionResolved;

    private KaleidoscopeOilCompatHelper() {}

    public static Item getCanonicalOilItem() {
        Item lard = BuiltInRegistries.ITEM.get(CANONICAL_LARD_ID);
        if (lard != Items.AIR) {
            return lard;
        }
        return BuiltInRegistries.ITEM.get(KC_OIL_ID);
    }

    public static boolean isOilItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.is(KC_OIL_TAG) || stack.is(C_LARD_TAG)) {
            return true;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return CANONICAL_LARD_ID.equals(key) || KC_OIL_ID.equals(key);
    }

    public static boolean isLegacyKcOil(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return KC_OIL_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static ItemInteractionResult tryInsertCanonicalOil(
            Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player == null) {
            return null;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() || isLegacyKcOil(held) || !isOilItem(held)) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null || !be.getClass().getName().endsWith(".OilPotBlockEntity")) {
            return null;
        }
        try {
            ensureReflection(be.getClass());
            if (getOilCountMethod == null || setOilCountMethod == null) {
                return null;
            }
            int current = (Integer) getOilCountMethod.invoke(be);
            int space = 256 - current;
            if (space <= 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            int insert = Math.min(space, held.getCount());
            setOilCountMethod.invoke(be, current + insert);
            if (!player.isCreative()) {
                held.shrink(insert);
            }
            player.playSound(SoundEvents.LANTERN_HIT, 1.0f, player.getRandom().nextFloat() * 0.2f + 0.4f);
            return ItemInteractionResult.SUCCESS;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void normalizeExtractedHandOil(Player player, InteractionHand hand) {
        if (player == null) {
            return;
        }
        ItemStack held = player.getItemInHand(hand);
        if (isLegacyKcOil(held)) {
            Item canonical = getCanonicalOilItem();
            if (canonical != Items.AIR && canonical != held.getItem()) {
                player.setItemInHand(hand, new ItemStack(canonical, held.getCount()));
            }
        }
    }

    public static void normalizeHandlerSlot(ItemStackHandler handler) {
        if (handler == null || handler.getSlots() <= 0) {
            return;
        }
        ItemStack current = handler.getStackInSlot(0);
        if (isLegacyKcOil(current)) {
            Item canonical = getCanonicalOilItem();
            if (canonical != Items.AIR && canonical != current.getItem()) {
                handler.setStackInSlot(0, new ItemStack(canonical, current.getCount()));
            }
        }
    }

    private static void ensureReflection(Class<?> clazz) {
        if (reflectionResolved) {
            return;
        }
        synchronized (KaleidoscopeOilCompatHelper.class) {
            if (reflectionResolved) {
                return;
            }
            try {
                getOilCountMethod = clazz.getMethod("getOilCount");
                setOilCountMethod = clazz.getMethod("setOilCount", int.class);
            } catch (Throwable ignored) {
                getOilCountMethod = null;
                setOilCountMethod = null;
            } finally {
                reflectionResolved = true;
            }
        }
    }
}
