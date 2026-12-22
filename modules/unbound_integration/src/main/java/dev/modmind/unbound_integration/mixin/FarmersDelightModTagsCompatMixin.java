package dev.modmind.unbound_integration.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Marker mixin targeting Farmer's Delight's ModTags so PrefabMixinPlugin.preApply
 * can restore the legacy CABBAGE_ROLL_INGREDIENTS TagKey field removed in FD 1.3.4,
 * maintaining 100% binary compatibility with Youkai's Homecoming 3.0.8.
 */
@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.tag.ModTags", remap = false)
public abstract class FarmersDelightModTagsCompatMixin {
}
