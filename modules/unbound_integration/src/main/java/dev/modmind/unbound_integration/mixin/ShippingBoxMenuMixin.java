package dev.modmind.unbound_integration.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Entry point for the dedicated-server class verification fix in UnboundCompatMixinPlugin. */
@Pseudo
@Mixin(targets = {
        "com.chinaex123.shipping_box.client.menu.ShippingBoxMenu",
        "com.chinaex123.shipping_box.client.menu.AutoShippingBoxMenu"
}, remap = false)
public abstract class ShippingBoxMenuMixin {}
