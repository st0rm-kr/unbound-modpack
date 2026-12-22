package dev.modmind.unbound_integration.unify;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modmind.unbound_integration.ModMindEntry;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Unifies block, crop, fishing, and mob loot drops for duplicate raw items
 * (e.g. Hearth & Harvest corn crops -> Cultural Delights corn_cob, duplicate
 * salt/seafood/pearls -> canonical items).
 */
public final class UnifyDropLootModifier extends LootModifier {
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

    public UnifyDropLootModifier(LootItemCondition[] conditionsIn) {
        super(conditionsIn);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        for (int i = 0; i < generatedLoot.size(); i++) {
            ItemStack stack = generatedLoot.get(i);
            if (stack.isEmpty() || !stack.isComponentsPatchEmpty()) {
                continue;
            }
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            ResourceLocation targetId = ItemUnification.DROP_TO_CANONICAL.get(key);
            if (targetId == null) {
                continue;
            }
            Item canonical = BuiltInRegistries.ITEM.get(targetId);
            if (canonical != Items.AIR && canonical != stack.getItem()) {
                generatedLoot.set(i, new ItemStack(canonical, stack.getCount()));
            }
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
