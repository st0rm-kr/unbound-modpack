package dev.modmind.unbound_integration.mixin;

import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Marker mixin targeting BlockEntityType at high priority so PrefabMixinPlugin.postApply
 * can guard Muffin's Thai's Delight's `muffins$init` injection against Placebo's
 * DeferredSet (used by Apotheosis & Hostile Neural Networks during mod construction).
 */
@Mixin(value = BlockEntityType.class, priority = 2000)
public abstract class BlockEntityTypeDeferredSetGuardMixin {
}
