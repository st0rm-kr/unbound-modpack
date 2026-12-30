package dev.modmind.unbound_integration.mixin;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.blockentity.grid.AENetworkedPoweredBlockEntity;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 扩展 ExtendedAE 的 ME 装罐机（ME Canner）：原生支持原版空玻璃瓶与水瓶的双向灌装/排空。
 * <ul>
 *   <li>填充模式：1× 空玻璃瓶 + 250 mB 水 → 1× 水瓶（可直接与 ME 样板供应器直连全自动，消耗 80 AE）</li>
 *   <li>排空模式：1× 水瓶 → 1× 空玻璃瓶 + 250 mB 水（消耗 80 AE）</li>
 * </ul>
 */
@Pseudo
@Mixin(targets = "com.glodblock.github.extendedae.common.tileentities.TileCaner", remap = false)
public abstract class ExtendedAeCanerBottleMixin extends AENetworkedPoweredBlockEntity {
    @Unique
    private static final long UNBOUND$BOTTLE_WATER_MB = 250L;
    @Unique
    private static final double UNBOUND$POWER_COST = 80.0;
    @Unique
    private static final Logger UNBOUND$LOGGER = LoggerFactory.getLogger("UnboundFix");
    @Unique
    private static final AtomicBoolean UNBOUND$LOGGED = new AtomicBoolean(false);

    @Shadow @Final private AppEngInternalInventory container;
    @Shadow @Final private GenericStackInv stuff;
    @Shadow private AEKey emptyKey;

    protected ExtendedAeCanerBottleMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "fill", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$fillGlassBottle(CallbackInfo ci) {
        if (!(this.getLevel() instanceof ServerLevel)) {
            return;
        }
        ItemStack stack = this.container.getStackInSlot(0);
        if (stack.isEmpty() || !stack.is(Items.GLASS_BOTTLE)) {
            return;
        }
        GenericStack fluid = this.stuff.getStack(0);
        if (fluid == null || !(fluid.what() instanceof AEFluidKey fluidKey)) {
            return;
        }
        if (fluidKey.getFluid() != Fluids.WATER || fluid.amount() < UNBOUND$BOTTLE_WATER_MB) {
            return;
        }
        if (this.getInternalCurrentPower() < UNBOUND$POWER_COST) {
            ci.cancel();
            return;
        }
        long extracted = this.stuff.extract(0, fluidKey, UNBOUND$BOTTLE_WATER_MB, Actionable.MODULATE);
        if (extracted == UNBOUND$BOTTLE_WATER_MB) {
            this.container.setItemDirect(0, PotionContents.createItemStack(Items.POTION, Potions.WATER));
            this.extractAEPower(UNBOUND$POWER_COST, Actionable.MODULATE, PowerMultiplier.CONFIG);
            if (UNBOUND$LOGGED.compareAndSet(false, true)) {
                UNBOUND$LOGGER.info("[UnboundFix] ExtendedAE ME Canner glass bottle <-> water bottle (250 mB) support active.");
            }
        }
        ci.cancel();
    }

    @Inject(method = "empty", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$emptyWaterBottle(CallbackInfo ci) {
        if (!(this.getLevel() instanceof ServerLevel)) {
            return;
        }
        ItemStack stack = this.container.getStackInSlot(0);
        if (!unbound$isPlainWaterBottle(stack)) {
            return;
        }
        AEFluidKey waterKey = AEFluidKey.of(Fluids.WATER);
        if (this.emptyKey != null && !this.emptyKey.equals(waterKey)) {
            return;
        }
        GenericStack existing = this.stuff.getStack(0);
        if (existing != null && !existing.what().equals(waterKey)) {
            return;
        }
        if (this.getInternalCurrentPower() < UNBOUND$POWER_COST) {
            ci.cancel();
            return;
        }
        if (this.stuff.insert(0, waterKey, UNBOUND$BOTTLE_WATER_MB, Actionable.SIMULATE) == UNBOUND$BOTTLE_WATER_MB) {
            this.stuff.insert(0, waterKey, UNBOUND$BOTTLE_WATER_MB, Actionable.MODULATE);
            this.container.setItemDirect(0, new ItemStack(Items.GLASS_BOTTLE));
            this.extractAEPower(UNBOUND$POWER_COST, Actionable.MODULATE, PowerMultiplier.CONFIG);
        }
        ci.cancel();
    }

    @Unique
    private static boolean unbound$isPlainWaterBottle(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.POTION)) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.WATER) && contents.customEffects().isEmpty();
    }
}
