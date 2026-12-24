package dev.modmind.unbound_integration.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

/**
 * Improves Shipping Box tooltip readability for tag-based pricing rules:
 * instead of displaying raw "#unbound:sell_t4" on hovered items, shows the hovered item's
 * actual localized display name (e.g. "[1个 锅包肉 → 155◎]").
 */
@Pseudo
@Mixin(targets = "com.chinaex123.shipping_box.client.tooltip.ExchangeTooltipProvider", remap = false)
public abstract class ShippingBoxTooltipPolishMixin {
    @Unique
    private static final ThreadLocal<ItemStack> UNBOUND$HOVERED_STACK = new ThreadLocal<>();
    @Unique
    private static volatile boolean unbound$init;
    @Unique
    private static Method unbound$getTag;

    @Inject(method = "getExchangeTooltip", at = @At("HEAD"))
    private static void unbound$captureStack(ItemStack stack, CallbackInfoReturnable<?> cir) {
        UNBOUND$HOVERED_STACK.set(stack);
    }

    @Inject(method = "getExchangeTooltip", at = @At("RETURN"))
    private static void unbound$clearStack(ItemStack stack, CallbackInfoReturnable<?> cir) {
        UNBOUND$HOVERED_STACK.remove();
    }

    @Inject(
            method = "getLocalizedItemName(Lcom/chinaex123/shipping_box/event/ExchangeRule$InputItem;)Lnet/minecraft/network/chat/Component;",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void unbound$useHoveredItemNameForTag(@Coerce Object inputItem, CallbackInfoReturnable<Component> cir) {
        ItemStack stack = UNBOUND$HOVERED_STACK.get();
        if (stack == null || stack.isEmpty() || inputItem == null) return;
        if (!unbound$init) {
            try {
                unbound$getTag = inputItem.getClass().getMethod("getTag");
            } catch (Throwable ignored) {
                unbound$getTag = null;
            }
            unbound$init = true;
        }
        if (unbound$getTag == null) return;
        try {
            Object tag = unbound$getTag.invoke(inputItem);
            if (tag instanceof String s && !s.isEmpty()) {
                cir.setReturnValue(stack.getHoverName().copy());
            }
        } catch (Throwable ignored) {
        }
    }
}
