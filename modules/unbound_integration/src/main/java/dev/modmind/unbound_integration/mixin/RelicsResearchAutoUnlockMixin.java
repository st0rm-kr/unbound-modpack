package dev.modmind.unbound_integration.mixin;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.Collections;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Removes the mandatory constellation research gate on Relics & RAR-Compat
 * (Artifacts) base abilities so relics take effect immediately upon equipping
 * in any Curios slot (including extra/universal slots), while preserving the
 * Relics XP leveling & upgrade progression system.
 */
@Pseudo
@Mixin(targets = "it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchData", remap = false)
public abstract class RelicsResearchAutoUnlockMixin {
    @Inject(method = "getStars", at = @At("HEAD"), cancellable = true)
    private void unbound$emptyStars(CallbackInfoReturnable<Map<?, ?>> cir) {
        cir.setReturnValue(Collections.emptyMap());
    }

    @Inject(method = "getLinks", at = @At("HEAD"), cancellable = true)
    private void unbound$emptyLinks(CallbackInfoReturnable<Multimap<?, ?>> cir) {
        cir.setReturnValue(ImmutableMultimap.of());
    }
}
