package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.client.PinyinSearchHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.pockyl.handson_delight.BookMath", remap = false)
public abstract class HandsOnDelightBookSearchMixin {
    @Inject(method = "matches", at = @At("RETURN"), cancellable = true, require = 0)
    private static void unbound$pinyinFallback(String query, String name, String id, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue()) && PinyinSearchHelper.matchesWithPinyin(query, name, id)) {
            cir.setReturnValue(true);
        }
    }
}
