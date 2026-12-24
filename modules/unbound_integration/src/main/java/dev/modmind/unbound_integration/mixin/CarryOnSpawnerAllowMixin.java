package dev.modmind.unbound_integration.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows CarryOn (Shift + Right-Click with empty hands) to pick up and relocate
 * vanilla Monster Spawners (minecraft:spawner), which are otherwise blocked by
 * NeoForge's default #c:relocation_not_supported tag.
 */
@Pseudo
@Mixin(targets = "tschipp.carryon.common.config.ListHandler", remap = false)
public abstract class CarryOnSpawnerAllowMixin {
    @Inject(
            method = "isPermitted(Lnet/minecraft/world/level/block/Block;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void unbound$allowSpawnerPickup(Block block, CallbackInfoReturnable<Boolean> cir) {
        if (block == Blocks.SPAWNER) {
            cir.setReturnValue(true);
        }
    }
}
