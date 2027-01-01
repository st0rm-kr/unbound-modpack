package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.xp.XpFluidCompat;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Create: Enchantment Industry 灌注机（Infuser）双向兼容与崩溃修复：
 * <ol>
 *   <li>管道注入 Cognition 认知流体时自动按精确 20:1 换算为 CEI 液态经验存入；</li>
 *   <li>修复 CEI 2.4.2 调用旧版 3 参 {@code EnchantmentTableStats.gatherStats(LevelReader, BlockPos, int)}
 *       与 ApothicEnchanting 1.6.4 的 2 参版本不匹配导致放置灌注机立即崩服的问题。</li>
 * </ol>
 */
@Pseudo
@Mixin(targets = "plus.dragons.createenchantmentindustry.integration.apothic_enchanting.common.processing.infuser.InfuserBlockEntity", remap = false)
public abstract class CeiInfuserCompatMixin {
    @Unique
    private static final Logger UNBOUND$LOGGER = LoggerFactory.getLogger("UnboundFix");
    @Unique
    private static final AtomicBoolean UNBOUND$LOGGED_STATS_FIX = new AtomicBoolean(false);

    @Unique
    private XpFluidCompat.CognitiumConvertingFluidHandler unbound$wrappedHandler;

    @Inject(
            method = "getFluidHandler(Lnet/minecraft/core/Direction;)Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private void unbound$wrapInfuserFluidHandler(Direction side, CallbackInfoReturnable<IFluidHandler> cir) {
        IFluidHandler original = cir.getReturnValue();
        if (original == null) {
            return;
        }
        if (this.unbound$wrappedHandler == null || this.unbound$wrappedHandler.delegate() != original) {
            this.unbound$wrappedHandler = new XpFluidCompat.CognitiumConvertingFluidHandler(original, "CEI Infuser");
        }
        cir.setReturnValue(this.unbound$wrappedHandler);
    }

    @Redirect(
            method = "updateInfusionStats()Z",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apothic_enchanting/table/EnchantmentTableStats;gatherStats(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;I)Ldev/shadowsoffire/apothic_enchanting/table/EnchantmentTableStats;"
            ),
            require = 0
    )
    private EnchantmentTableStats unbound$redirectGatherStats(LevelReader level, BlockPos pos, int unused) {
        if (UNBOUND$LOGGED_STATS_FIX.compareAndSet(false, true)) {
            UNBOUND$LOGGER.info("[UnboundFix] Redirected CEI InfuserBlockEntity.updateInfusionStats -> ApothicEnchanting 1.6.4 gatherStats(LevelReader, BlockPos).");
        }
        return EnchantmentTableStats.gatherStats(level, pos);
    }
}
