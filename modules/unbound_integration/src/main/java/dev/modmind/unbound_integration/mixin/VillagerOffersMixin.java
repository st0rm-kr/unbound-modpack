package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.unify.TradeUnification;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractVillager.class)
public abstract class VillagerOffersMixin {
    // Includes saved offers. Do not force lazy trade generation when loading chunks.
    @Inject(method = "getOffers", at = @At("RETURN"))
    private void unbound$migrateOffers(CallbackInfoReturnable<MerchantOffers> cir) {
        cir.getReturnValue().forEach(TradeUnification::normalize);
    }
}
