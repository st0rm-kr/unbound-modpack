package dev.modmind.unbound_integration.xp;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Cognition 认知（20 mB = 1 XP）与机械动力附魔工业 / 生物动力液态经验（1 mB = 1 XP）
 * 原生管道双向 20:1 精确守恒换算工具。
 *
 * <p>带槽位级余数累加器（0..19 mB），保证即使在机械动力低转速泵（如 16 RPM = 8 mB/tick）下
 * 也能无卡滞、零损耗、零复制地流式转换，且 SIMULATE 与 EXECUTE 严格一致。
 */
public final class XpFluidCompat {
    public static final int COGNITIUM_PER_XP = 20;

    public static final ResourceLocation COGNITIUM_ID =
            ResourceLocation.fromNamespaceAndPath("cognition", "cognitium_source");
    public static final ResourceLocation CEI_EXPERIENCE_ID =
            ResourceLocation.fromNamespaceAndPath("create_enchantment_industry", "experience");
    public static final ResourceLocation BIOTECH_EXPERIENCE_ID =
            ResourceLocation.fromNamespaceAndPath("create_biotech", "experience");

    private static final Logger LOGGER = LoggerFactory.getLogger("UnboundFix");
    private static final AtomicBoolean LOGGED_TO_CREATE = new AtomicBoolean(false);
    private static final AtomicBoolean LOGGED_TO_COGNITION = new AtomicBoolean(false);

    private XpFluidCompat() {
    }

    public static boolean isCognitium(FluidStack stack) {
        return stack != null && !stack.isEmpty() && isCognitium(stack.getFluid());
    }

    public static boolean isCognitium(Fluid fluid) {
        return fluid != null && fluid != Fluids.EMPTY && COGNITIUM_ID.equals(BuiltInRegistries.FLUID.getKey(fluid));
    }

    public static boolean isCreateExperience(FluidStack stack) {
        return stack != null && !stack.isEmpty() && isCreateExperience(stack.getFluid());
    }

    public static boolean isCreateExperience(Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) {
            return false;
        }
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(fluid);
        return CEI_EXPERIENCE_ID.equals(key) || BIOTECH_EXPERIENCE_ID.equals(key);
    }

    public static Fluid getCognitiumFluid() {
        Fluid fluid = BuiltInRegistries.FLUID.get(COGNITIUM_ID);
        return fluid == Fluids.EMPTY ? null : fluid;
    }

    public static Fluid getCreateExperienceFluid() {
        Fluid cei = BuiltInRegistries.FLUID.get(CEI_EXPERIENCE_ID);
        if (cei != Fluids.EMPTY) {
            return cei;
        }
        Fluid biotech = BuiltInRegistries.FLUID.get(BIOTECH_EXPERIENCE_ID);
        return biotech == Fluids.EMPTY ? null : biotech;
    }

    public static void logToCreateOnce(String targetName) {
        if (LOGGED_TO_CREATE.compareAndSet(false, true)) {
            LOGGER.info("[UnboundFix] Native Cognitium (20 mB) -> Create Experience (1 mB) pipe conversion active (first target: {}).", targetName);
        }
    }

    public static void logToCognitionOnce() {
        if (LOGGED_TO_COGNITION.compareAndSet(false, true)) {
            LOGGER.info("[UnboundFix] Native Create Experience (1 mB) -> Cognition Obelisk Cognitium (20 mB) pipe conversion active.");
        }
    }

    /**
     * 将输入的 {@code cognition:cognitium_source} 按精确 20:1 比例写入只接受 1:1 液态经验的机械动力储罐。
     *
     * @return 实际消耗的认知流体量（mB）
     */
    public static int fillCognitiumIntoCreateTank(
            FluidStack resource,
            IFluidHandler.FluidAction action,
            IntSupplier remainderGetter,
            IntConsumer remainderSetter,
            Function<FluidStack, Integer> simFiller,
            Function<FluidStack, Integer> execFiller,
            String targetName
    ) {
        if (resource == null || resource.isEmpty() || resource.getAmount() <= 0) {
            return 0;
        }
        Fluid createXp = getCreateExperienceFluid();
        if (createXp == null) {
            return 0;
        }

        int amount = resource.getAmount();
        int rem = Math.max(0, Math.min(COGNITIUM_PER_XP - 1, remainderGetter.getAsInt()));
        int maxNeededXp = (int) Math.min(Integer.MAX_VALUE, ((long) amount + rem + COGNITIUM_PER_XP - 1L) / COGNITIUM_PER_XP);
        if (maxNeededXp <= 0) {
            return 0;
        }

        int maxCreateSpace = simFiller.apply(new FluidStack(createXp, maxNeededXp));
        if (maxCreateSpace <= 0) {
            return 0;
        }

        long maxCogCapacity = (long) maxCreateSpace * COGNITIUM_PER_XP - rem;
        if (maxCogCapacity <= 0L) {
            return 0;
        }

        int acceptedCog = (int) Math.min(amount, maxCogCapacity);
        long totalCog = (long) rem + acceptedCog;
        int xpToInsert = (int) (totalCog / COGNITIUM_PER_XP);
        int newRem = (int) (totalCog % COGNITIUM_PER_XP);

        if (action.simulate()) {
            if (xpToInsert > 0) {
                int simActual = simFiller.apply(new FluidStack(createXp, xpToInsert));
                if (simActual < xpToInsert) {
                    long clamped = Math.max(0L, (long) simActual * COGNITIUM_PER_XP - rem);
                    return (int) Math.min(amount, clamped);
                }
            }
            return acceptedCog;
        }

        if (xpToInsert > 0) {
            int actualXp = execFiller.apply(new FluidStack(createXp, xpToInsert));
            if (actualXp <= 0) {
                return 0;
            }
            logToCreateOnce(targetName);
            if (actualXp == xpToInsert) {
                remainderSetter.accept(newRem);
                return acceptedCog;
            }
            long consumed = Math.max(0L, (long) actualXp * COGNITIUM_PER_XP - rem);
            remainderSetter.accept(0);
            return (int) Math.min(amount, consumed);
        }

        logToCreateOnce(targetName);
        remainderSetter.accept(newRem);
        return acceptedCog;
    }

    /**
     * 通用 IFluidHandler 包装器：拦截认知流体写入并按 20:1 转为 CEI 液态经验注入底层储罐。
     */
    public static final class CognitiumConvertingFluidHandler implements IFluidHandler {
        private final IFluidHandler delegate;
        private final String targetName;
        private int cognitiumRemainder;

        public CognitiumConvertingFluidHandler(IFluidHandler delegate, String targetName) {
            this.delegate = delegate;
            this.targetName = targetName;
        }

        public IFluidHandler delegate() {
            return this.delegate;
        }

        @Override
        public int getTanks() {
            return this.delegate.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return this.delegate.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return this.delegate.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            if (XpFluidCompat.isCognitium(stack)) {
                Fluid createXp = XpFluidCompat.getCreateExperienceFluid();
                if (createXp != null && this.delegate.isFluidValid(tank, new FluidStack(createXp, 1))) {
                    return true;
                }
            }
            return this.delegate.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (XpFluidCompat.isCognitium(resource)) {
                return XpFluidCompat.fillCognitiumIntoCreateTank(
                        resource,
                        action,
                        () -> this.cognitiumRemainder,
                        r -> this.cognitiumRemainder = r,
                        s -> this.delegate.fill(s, FluidAction.SIMULATE),
                        s -> this.delegate.fill(s, FluidAction.EXECUTE),
                        this.targetName
                );
            }
            return this.delegate.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return this.delegate.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return this.delegate.drain(maxDrain, action);
        }
    }
}
