package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.prefab.PrefabUndergroundSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

/**
 * Hooks Prefab Custom Addon's AsyncBuildManager to perform a silent full-volume pre-excavation
 * (clearing stone, dirt, trees, water, lava, waterlogged blocks with zero drops) before placing
 * underground blueprints, and registers a 4-second ServerTickEvent.Post drop-sweep window.
 */
@Pseudo
@Mixin(targets = "com.prefab.addon.structure.AsyncBuildManager", remap = false)
public abstract class PrefabAsyncBuildClearMixin {

    @Inject(
            method = "startTask(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;Lnet/minecraft/core/Direction;Lcom/prefab/addon/config/BuildAnimationMode;ZZLjava/util/Map;Lnet/minecraft/nbt/ListTag;)V",
            at = @At("HEAD"),
            require = 0
    )
    private static void unbound$preClearUndergroundVolume(
            ServerPlayer player,
            Level level,
            BlockPos origin,
            String packName,
            String constructionId,
            List<?> blocks,
            Direction houseFacing,
            @Coerce Object animationMode,
            boolean silent,
            boolean keepChestItems,
            Map<BlockPos, CompoundTag> chestItemTags,
            ListTag pendingEntities,
            CallbackInfo ci
    ) {
        PrefabUndergroundSupport.clearVolumeBeforeBuild(player, level, origin, constructionId, blocks, houseFacing);
    }
}
