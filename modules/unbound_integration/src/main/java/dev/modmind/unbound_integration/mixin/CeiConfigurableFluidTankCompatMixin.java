package dev.modmind.unbound_integration.mixin;

import com.simibubi.create.foundation.fluid.SmartFluidTank;
import dev.modmind.unbound_integration.xp.XpFluidCompat;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 让 Create: Enchantment Industry 使用 ConfigurableFluidTank 的经验储罐
 * （烈焰人附魔室、烈焰人锻造室、经典烈焰人附魔室、经验灯笼）直接接受 Cognition 认知流体，
 * 按精确 20:1 换算为 CEI 液态经验存入；非经验储罐（染料、龙息、禁止注入的特殊槽）完全不受影响。
 */
@Pseudo
@Mixin(targets = "plus.dragons.createdragonsplus.common.fluids.tank.ConfigurableFluidTank", remap = false)
public abstract class CeiConfigurableFluidTankCompatMixin extends SmartFluidTank {
    @Shadow
    protected Predicate<FluidStack> insertion;

    @Unique
    private int unbound$cognitiumRemainder;

    protected CeiConfigurableFluidTankCompatMixin(int capacity, Consumer<FluidStack> updateCallback) {
        super(capacity, updateCallback);
    }

    @Inject(
            method = "fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void unbound$fillCognitiumIntoExperienceTank(
            FluidStack resource,
            IFluidHandler.FluidAction action,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (!XpFluidCompat.isCognitium(resource)) {
            return;
        }
        if (this.insertion.test(resource)) {
            return;
        }
        Fluid createXp = XpFluidCompat.getCreateExperienceFluid();
        if (createXp == null || !this.insertion.test(new FluidStack(createXp, 1))) {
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
                "CEI ConfigurableFluidTank"
        );
        cir.setReturnValue(consumed);
    }
}
