package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.xp.XpFluidCompat;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让 Create: Biotech 的唤魔者附魔室（Evoker Enchanting Chamber）直接接受管道输入的 Cognition 认知流体，
 * 按精确 20:1 比例换算为液态经验存入。
 */
@Pseudo
@Mixin(targets = "com.nobodiiiii.createbiotech.content.evokerenchantingchamber.EvokerEnchantingChamberBlockEntity$ChamberFluidHandler", remap = false)
public abstract class CreateBiotechEvokerChamberCompatMixin {
    @Unique
    private int unbound$cognitiumRemainder;

    @Inject(
            method = "isFluidValid(ILnet/neoforged/neoforge/fluids/FluidStack;)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void unbound$acceptCognitium(int tank, FluidStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (tank == 0 && XpFluidCompat.isCognitium(stack)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void unbound$fillCognitium(
            FluidStack resource,
            IFluidHandler.FluidAction action,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (!XpFluidCompat.isCognitium(resource)) {
            return;
        }
        IFluidHandler self = (IFluidHandler) (Object) this;
        int consumed = XpFluidCompat.fillCognitiumIntoCreateTank(
                resource,
                action,
                () -> this.unbound$cognitiumRemainder,
                r -> this.unbound$cognitiumRemainder = r,
                s -> self.fill(s, IFluidHandler.FluidAction.SIMULATE),
                s -> self.fill(s, IFluidHandler.FluidAction.EXECUTE),
                "CreateBiotech EvokerEnchantingChamber"
        );
        cir.setReturnValue(consumed);
    }
}
