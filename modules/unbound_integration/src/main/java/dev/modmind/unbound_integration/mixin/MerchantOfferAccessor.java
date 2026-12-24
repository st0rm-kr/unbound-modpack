package dev.modmind.unbound_integration.mixin;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MerchantOffer.class)
public interface MerchantOfferAccessor {
    @Mutable @Accessor("baseCostA") void unbound$setCostA(ItemCost cost);
    @Mutable @Accessor("costB") void unbound$setCostB(Optional<ItemCost> cost);
    @Mutable @Accessor("result") void unbound$setResult(ItemStack result);
}
