package dev.modmind.unbound_integration.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** 仅为动态选中的目标触发 PrefabMixinPlugin.preApply，在重算栈帧前移除客户端路径。 */
@Pseudo
@Mixin(targets = "com.prefab.addon.config.PlayerPreferences", remap = false)
abstract class PrefabPreferencesMixin {}
