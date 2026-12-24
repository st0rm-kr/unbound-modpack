package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.compat.KaleidoscopeOilCompatHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.OilPotHandler", remap = false)
public abstract class KaleidoscopeOilPotHandlerMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void unbound$normalizeInitialOil(@Coerce Object oilPot, CallbackInfo ci) {
        KaleidoscopeOilCompatHelper.normalizeHandlerSlot((ItemStackHandler) (Object) this);
    }

    @Inject(method = "setOilCount", at = @At("RETURN"))
    private void unbound$normalizeSetOilCount(int oilCount, CallbackInfo ci) {
        KaleidoscopeOilCompatHelper.normalizeHandlerSlot((ItemStackHandler) (Object) this);
    }

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void unbound$acceptCanonicalOil(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (KaleidoscopeOilCompatHelper.isOilItem(stack)) {
            cir.setReturnValue(true);
        }
    }
}
