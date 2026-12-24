package dev.modmind.unbound_integration.unify;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modmind.unbound_integration.ModMindEntry;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Unifies block, crop, fishing, and mob loot drops for duplicate raw items
 * (e.g. Hearth & Harvest corn crops -> Cultural Delights corn_cob, duplicate
 * salt/seafood/pearls/lard -> canonical items), and runs a LOWEST-priority
 * LivingDropsEvent sweep after all mod GLMs to prevent duplicate drops and
 * ensure killing pig-family mobs with any knife yields canonical butchercraft:lard.
 */
public final class UnifyDropLootModifier extends LootModifier {
    private static final ResourceLocation CANONICAL_LARD_ID =
            ResourceLocation.fromNamespaceAndPath("butchercraft", "lard");
    private static final TagKey<EntityType<?>> PIG_OIL_SOURCE =
            TagKey.create(Registries.ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "pig_oil_source"));
    private static final TagKey<Item> KC_KITCHEN_KNIFE =
            TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "kitchen_knife"));
    private static final TagKey<Item> C_TOOLS_KNIFE =
            TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath("c", "tools/knife"));
    private static final TagKey<Item> C_TOOLS_KNIVES =
            TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath("c", "tools/knives"));
    private static final TagKey<Item> FD_KNIVES =
            TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath("farmersdelight", "tools/knives"));

    public static final MapCodec<UnifyDropLootModifier> CODEC = RecordCodecBuilder.mapCodec(
            inst -> codecStart(inst).apply(inst, UnifyDropLootModifier::new)
    );

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ModMindEntry.MOD_ID);

    static {
        SERIALIZERS.register("unify_drops", () -> CODEC);
    }

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }

    public static void registerGameEvents(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, UnifyDropLootModifier::onLivingDropsLowest);
    }

    public UnifyDropLootModifier(LootItemCondition[] conditionsIn) {
        super(conditionsIn);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        for (int i = 0; i < generatedLoot.size(); i++) {
            ItemStack unified = unifyStack(generatedLoot.get(i));
            if (unified != null) {
                generatedLoot.set(i, unified);
            }
        }
        return generatedLoot;
    }

    private static void onLivingDropsLowest(LivingDropsEvent event) {
        // 1. Post-GLM canonical sweep: unify items added by other mods' GLMs (e.g. kaleidoscope_cookery:pig -> oil)
        for (ItemEntity entity : event.getDrops()) {
            ItemStack unified = unifyStack(entity.getItem());
            if (unified != null) {
                entity.setItem(unified);
            }
        }

        // 2. Fallback for pig-family mobs killed with knives whose loot path bypassed kaleidoscope_cookery:pig
        //    (e.g. butchercraft:butcher_knife swapping lootTable to butchercraft:butcher_knife/pig)
        LivingEntity victim = event.getEntity();
        if (victim == null || !(victim.getType() == EntityType.PIG || victim.getType().is(PIG_OIL_SOURCE))) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity living)) {
            return;
        }
        ItemStack weapon = living.getMainHandItem();
        if (weapon.isEmpty() || !isAnyKnife(weapon)) {
            return;
        }
        Item lard = BuiltInRegistries.ITEM.get(CANONICAL_LARD_ID);
        if (lard == Items.AIR) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemStack st = drop.getItem();
            if (!st.isEmpty() && st.getItem() == lard) {
                return;
            }
        }
        int count = 1 + victim.getRandom().nextInt(2);
        int looting = victim.level().registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(Enchantments.LOOTING)
                .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, weapon))
                .orElse(0);
        if (looting > 0) {
            count += victim.getRandom().nextInt(looting + 1);
        }
        event.getDrops().add(new ItemEntity(
                victim.level(), victim.getX(), victim.getY(), victim.getZ(), new ItemStack(lard, count)));
    }

    private static ItemStack unifyStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isComponentsPatchEmpty()) {
            return null;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        ResourceLocation targetId = ItemUnification.DROP_TO_CANONICAL.get(key);
        if (targetId == null) {
            return null;
        }
        Item canonical = BuiltInRegistries.ITEM.get(targetId);
        if (canonical != Items.AIR && canonical != stack.getItem()) {
            return new ItemStack(canonical, stack.getCount());
        }
        return null;
    }

    private static boolean isAnyKnife(ItemStack weapon) {
        return weapon.is(KC_KITCHEN_KNIFE)
                || weapon.is(C_TOOLS_KNIFE)
                || weapon.is(C_TOOLS_KNIVES)
                || weapon.is(FD_KNIVES);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
