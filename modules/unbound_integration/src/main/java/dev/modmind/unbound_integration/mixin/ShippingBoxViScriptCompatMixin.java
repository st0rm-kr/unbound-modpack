package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.compat.ShippingBoxViScriptBridge;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.chinaex123.shipping_box.compat.ViScriptShop.ViScriptShopUtil", remap = false)
public abstract class ShippingBoxViScriptCompatMixin {
    @Inject(method = "isAvailable", at = @At("HEAD"), cancellable = true)
    private static void unbound$isAvailable(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(ShippingBoxViScriptBridge.isAvailable());
    }

    @Inject(method = "addMoney", at = @At("HEAD"), cancellable = true)
    private static void unbound$addMoney(ServerPlayer player, int amount, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(ShippingBoxViScriptBridge.addMoney(player, amount));
    }

    @Inject(method = "getMoney", at = @At("HEAD"), cancellable = true)
    private static void unbound$getMoney(ServerPlayer player, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(ShippingBoxViScriptBridge.getMoney(player));
    }
}
