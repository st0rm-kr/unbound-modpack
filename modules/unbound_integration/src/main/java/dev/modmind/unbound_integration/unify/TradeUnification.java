package dev.modmind.unbound_integration.unify;

import dev.modmind.unbound_integration.mixin.MerchantOfferAccessor;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

public final class TradeUnification {
    private TradeUnification() {}

    public static void register(IEventBus game) {
        game.addListener(EventPriority.LOWEST, (VillagerTradesEvent event) ->
                event.getTrades().values().forEach(TradeUnification::wrap));
        game.addListener(EventPriority.LOWEST, (WandererTradesEvent event) -> {
            wrap(event.getGenericTrades());
            wrap(event.getRareTrades());
        });
    }

    private static void wrap(List<ItemListing> listings) {
        listings.replaceAll(listing -> listing instanceof UnifiedListing ? listing : new UnifiedListing(listing));
    }

    private record UnifiedListing(ItemListing original) implements ItemListing {
        @Override public MerchantOffer getOffer(Entity entity, RandomSource random) {
            MerchantOffer offer = original.getOffer(entity, random);
            if (offer != null) normalize(offer);
            return offer;
        }
    }

    private static Item replacement(ItemStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return null;
        var id = ItemUnification.DROP_TO_CANONICAL.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        return id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }

    private static ItemCost convert(ItemCost cost) {
        if (!cost.components().alwaysMatches()) return cost;
        var item = replacement(cost.itemStack());
        return item == null ? cost : new ItemCost(item, cost.count());
    }

    // Keep the original object, including its use count, price adjustments, XP, rewards and mod data.
    public static void normalize(MerchantOffer offer) {
        var access = (MerchantOfferAccessor) offer;
        var first = convert(offer.getItemCostA());
        if (first != offer.getItemCostA()) access.unbound$setCostA(first);
        offer.getItemCostB().ifPresent(cost -> {
            var second = convert(cost);
            if (second != cost) access.unbound$setCostB(Optional.of(second));
        });
        var result = offer.getResult();
        var item = replacement(result);
        if (item != null) access.unbound$setResult(new ItemStack(item, result.getCount()));
    }
}
