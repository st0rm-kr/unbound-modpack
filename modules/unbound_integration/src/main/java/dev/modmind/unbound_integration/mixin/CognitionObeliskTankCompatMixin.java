package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.xp.XpFluidCompat;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让 Cognition 经验方尖碑（Experience Obelisk）的储罐直接接受机械动力液态经验（1 mB = 1 XP），
 * 并按精确 1:20 比例自动换算存入认知流体（20 mB = 1 XP），避免直接按 1:1 写入导致 20 倍经验缩水。
 */
@Pseudo
@Mixin(targets = "com.cyanogen.cognition.block_entities.ExperienceObeliskEntity$ExperienceObeliskTank", remap = false)
public abstract class CognitionObeliskTankCompatMixin extends FluidTank {
    protected CognitionObeliskTankCompatMixin(int capacity) {
        super(capacity);
    }

    @Inject(
            method = "isFluidValid(Lnet/neoforged/neoforge/fluids/FluidStack;)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void unbound$acceptCreateExperience(FluidStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (XpFluidCompat.isCreateExperience(stack)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void unbound$fillCreateExperienceAsCognitium(
            FluidStack resource,
            IFluidHandler.FluidAction action,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (!XpFluidCompat.isCreateExperience(resource)) {
            return;
        }
        Fluid cognitium = XpFluidCompat.getCognitiumFluid();
        if (cognitium == null) {
            cir.setReturnValue(0);
            return;
        }
        int spaceCog = this.getCapacity() - this.getFluidAmount();
        int maxCei = Math.min(resource.getAmount(), Math.max(0, spaceCog / XpFluidCompat.COGNITIUM_PER_XP));
        if (maxCei <= 0) {
            cir.setReturnValue(0);
            return;
        }
        int filledCog = super.fill(new FluidStack(cognitium, maxCei * XpFluidCompat.COGNITIUM_PER_XP), action);
        if (filledCog > 0 && action.execute()) {
            XpFluidCompat.logToCognitionOnce();
        }
        cir.setReturnValue(filledCog / XpFluidCompat.COGNITIUM_PER_XP);
    }
}
