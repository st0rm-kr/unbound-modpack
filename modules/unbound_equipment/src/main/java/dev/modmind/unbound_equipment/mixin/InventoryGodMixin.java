package dev.modmind.unbound_equipment.mixin;

import dev.modmind.unbound_equipment.GodGuard;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Inventory.class, remap = false)
public abstract class InventoryGodMixin {
    @Shadow @Final public Player player;

    @Inject(method = "clearContent", at = @At("HEAD"), cancellable = true)
    private void unbound_blockInventoryWipe(CallbackInfo ci) {
        if (GodGuard.isProtected(this.player)) {
            ci.cancel();
        }
    }
}
