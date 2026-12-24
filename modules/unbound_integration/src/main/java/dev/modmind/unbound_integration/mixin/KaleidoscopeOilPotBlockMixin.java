package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.compat.KaleidoscopeOilCompatHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.OilPotBlock", remap = false)
public abstract class KaleidoscopeOilPotBlockMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void unbound$insertCanonicalLard(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<ItemInteractionResult> cir) {
        ItemInteractionResult handled = KaleidoscopeOilCompatHelper.tryInsertCanonicalOil(level, pos, player, hand);
        if (handled != null) {
            cir.setReturnValue(handled);
        }
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void unbound$extractCanonicalLard(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (cir.getReturnValue() == ItemInteractionResult.SUCCESS) {
            KaleidoscopeOilCompatHelper.normalizeExtractedHandOil(player, hand);
        }
    }
}
