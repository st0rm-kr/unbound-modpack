package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.prefab.PrefabClientAutoSinkHelper;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks Prefab Custom Addon's CustomStructureGui to automatically sink underground blueprints
 * (e.g. jiangnan_grand_estate) flush with the player's ground level when opening 3D preview or GUI.
 */
@Pseudo
@Mixin(targets = "com.prefab.addon.client.gui.CustomStructureGui", remap = false)
public abstract class PrefabPreviewAutoSinkMixin {

    @ModifyVariable(
            method = "handlePreviewButtonClick()V",
            at = @At("STORE"),
            ordinal = 0,
            require = 0
    )
    private static BlockPos unbound$autoSinkPreviewPos(BlockPos previewPos) {
        return PrefabClientAutoSinkHelper.adjustClientPreviewPos(previewPos);
    }

    @Inject(
            method = "open(Lcom/prefab/addon/extension/ConstructionInfo;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;)V",
            at = @At("TAIL"),
            require = 0
    )
    private static void unbound$autoSinkGuiOpen(@Coerce Object info, @Coerce Object stack, BlockPos pos, CallbackInfo ci) {
        PrefabClientAutoSinkHelper.adjustClientGuiOpenPos();
    }

    @Inject(
            method = "openFromTerminal(Lcom/prefab/addon/extension/ConstructionInfo;Lnet/minecraft/core/BlockPos;)V",
            at = @At("TAIL"),
            require = 0
    )
    private static void unbound$autoSinkTerminalOpen(@Coerce Object info, BlockPos pos, CallbackInfo ci) {
        PrefabClientAutoSinkHelper.adjustClientGuiOpenPos();
    }
}
