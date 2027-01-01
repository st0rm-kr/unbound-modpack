package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.xp.XpFluidCompat;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 允许 Create: Biotech 的经验泵（Experience Pump）直接从 Cognition 经验方尖碑或储罐抽取认知流体。
 */
@Pseudo
@Mixin(targets = "com.nobodiiiii.createbiotech.content.experience.ExperiencePumpBlockEntity$ExperiencePumpFluidTransferBehaviour", remap = false)
public abstract class CreateBiotechExperiencePumpCompatMixin {
    @Inject(
            method = "canPullFluidFrom(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void unbound$allowPullingCognitium(
            FluidStack fluid,
            BlockState state,
            Direction direction,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (XpFluidCompat.isCognitium(fluid)) {
            cir.setReturnValue(true);
        }
    }
}
