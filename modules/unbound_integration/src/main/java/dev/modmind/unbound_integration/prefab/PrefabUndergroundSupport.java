package dev.modmind.unbound_integration.prefab;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-safe underground blueprint support for Prefab Custom Addon structures:
 * 1. Central sink-depth registry shared with client auto-sink helper.
 * 2. Silent full-volume pre-excavation clearing (terrain, trees, water, lava, waterlogged blocks,
 *    block entities) with zero item drops prior to AsyncBuildManager placing non-air blocks.
 * 3. Post-build stray ItemEntity cleanup across the structure bounding box.
 */
public final class PrefabUndergroundSupport {
    static final Logger LOGGER = LoggerFactory.getLogger("UnboundPrefab");

    /**
     * Maps normalized constructionId -> vertical sink offset below player feet / clicked block above.
     * For jiangnan_grand_estate: 1F courtyard grass is at local Y=44, so player standing on grass (Y_grass + 1)
     * needs origin.Y = (Y_grass + 1) - 45 = Y_grass - 44, aligning local Y=44 flush with Y_grass.
     */
    private static final Map<String, Integer> UNDERGROUND_SINK_DEPTHS = Map.of(
            "jiangnan_grand_estate", 45
    );

    private static final Map<UUID, DelayedDropSweep> ACTIVE_DROP_SWEEPS = new ConcurrentHashMap<>();

    private static final class DelayedDropSweep {
        final Level level;
        final AABB box;
        final String constructionId;
        int remainingTicks;
        int totalRemoved;

        DelayedDropSweep(Level level, AABB box, String constructionId, int remainingTicks) {
            this.level = level;
            this.box = box;
            this.constructionId = constructionId;
            this.remainingTicks = remainingTicks;
        }
    }

    private static volatile Field blockDataPosField;
    private static volatile Field taskPlayerField;
    private static volatile Field taskLevelField;
    private static volatile Field taskConstructionIdField;

    private PrefabUndergroundSupport() {}

    public static String normalizeId(String rawId) {
        if (rawId == null || rawId.isEmpty()) return "";
        String lower = rawId.trim().toLowerCase(Locale.ROOT);
        int colon = lower.lastIndexOf(':');
        if (colon >= 0 && colon + 1 < lower.length()) {
            lower = lower.substring(colon + 1);
        }
        int slash = lower.lastIndexOf('/');
        if (slash >= 0 && slash + 1 < lower.length()) {
            lower = lower.substring(slash + 1);
        }
        if (lower.endsWith(".nbt")) {
            lower = lower.substring(0, lower.length() - 4);
        }
        return lower;
    }

    public static int getSinkDepth(String constructionId) {
        return UNDERGROUND_SINK_DEPTHS.getOrDefault(normalizeId(constructionId), 0);
    }

    public static boolean shouldAutoClear(String constructionId) {
        return getSinkDepth(constructionId) > 0;
    }

    public static void clearVolumeBeforeBuild(
            ServerPlayer player,
            Level level,
            BlockPos origin,
            String constructionId,
            List<?> blocks,
            Direction houseFacing
    ) {
        if (level == null || level.isClientSide() || origin == null || blocks == null || blocks.isEmpty()) {
            return;
        }
        if (!shouldAutoClear(constructionId)) {
            return;
        }

        try {
            int rotSteps = facingToRotationSteps(houseFacing);
            int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

            Field posField = blockDataPosField;
            for (Object entry : blocks) {
                if (entry == null) continue;
                if (posField == null) {
                    posField = entry.getClass().getField("pos");
                    posField.setAccessible(true);
                    blockDataPosField = posField;
                }
                Object rawPos = posField.get(entry);
                if (!(rawPos instanceof BlockPos local)) continue;

                int rx = local.getX();
                int ry = local.getY();
                int rz = local.getZ();
                for (int s = 0; s < rotSteps; s++) {
                    int nextX = rz;
                    int nextZ = -rx;
                    rx = nextX;
                    rz = nextZ;
                }
                int wx = origin.getX() + rx;
                int wy = origin.getY() + ry;
                int wz = origin.getZ() + rz;

                if (wx < minX) minX = wx;
                if (wy < minY) minY = wy;
                if (wz < minZ) minZ = wz;
                if (wx > maxX) maxX = wx;
                if (wy > maxY) maxY = wy;
                if (wz > maxZ) maxZ = wz;
            }

            if (minX > maxX) return;

            int minBuildY = level.getMinBuildHeight();
            int bedrockGuardY = minBuildY + 4;
            int clampedMinY = Math.max(minBuildY, minY);
            int clampedMaxY = Math.min(level.getMaxBuildHeight() - 1, maxY);

            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            BlockState air = Blocks.AIR.defaultBlockState();
            int silentFlags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            int clearedBlocks = 0;
            int clearedFluids = 0;

            for (int y = clampedMaxY; y >= clampedMinY; y--) {
                for (int z = minZ; z <= maxZ; z++) {
                    for (int x = minX; x <= maxX; x++) {
                        cursor.set(x, y, z);
                        BlockState existing = level.getBlockState(cursor);
                        boolean hasFluid = !existing.getFluidState().isEmpty();
                        if (existing.isAir() && !hasFluid) continue;
                        if (existing.is(Blocks.BEDROCK) || (y <= bedrockGuardY && existing.getDestroySpeed(level, cursor) < 0)) {
                            continue;
                        }
                        if (existing.hasBlockEntity()) {
                            level.removeBlockEntity(cursor);
                        }
                        level.setBlock(cursor, air, silentFlags);
                        clearedBlocks++;
                        if (hasFluid) clearedFluids++;
                    }
                }
            }

            AABB sweepBox = new AABB(minX - 3, clampedMinY - 2, minZ - 3, maxX + 4, clampedMaxY + 4, maxZ + 4);
            int preDropsRemoved = discardItemEntities(level, sweepBox);
            if (player != null) {
                ACTIVE_DROP_SWEEPS.put(player.getUUID(), new DelayedDropSweep(level, sweepBox, constructionId, 80));
            }

            LOGGER.info("[UnboundPrefab] Pre-cleared volume for '{}' ({}x{}x{}, facing={}, rot={}): cleared={} blocks (fluids={}), preDropsRemoved={}, bounds=[{},{},{}]..[{},{},{}]",
                    constructionId,
                    (maxX - minX + 1), (clampedMaxY - clampedMinY + 1), (maxZ - minZ + 1),
                    houseFacing, rotSteps,
                    clearedBlocks, clearedFluids, preDropsRemoved,
                    minX, clampedMinY, minZ, maxX, clampedMaxY, maxZ);
        } catch (Throwable t) {
            LOGGER.error("[UnboundPrefab] Failed to pre-clear volume for '{}'", constructionId, t);
        }
    }

    public static void sweepDropsAfterBuild(Object buildTask) {
        if (buildTask == null) return;
        try {
            Class<?> taskClass = buildTask.getClass();
            if (taskPlayerField == null) {
                Field f = taskClass.getField("player");
                f.setAccessible(true);
                taskPlayerField = f;
            }
            if (taskLevelField == null) {
                Field f = taskClass.getField("level");
                f.setAccessible(true);
                taskLevelField = f;
            }
            if (taskConstructionIdField == null) {
                Field f = taskClass.getField("constructionId");
                f.setAccessible(true);
                taskConstructionIdField = f;
            }

            Object rawPlayer = taskPlayerField.get(buildTask);
            Object rawLevel = taskLevelField.get(buildTask);
            Object rawId = taskConstructionIdField.get(buildTask);
            if (!(rawPlayer instanceof ServerPlayer player) || !(rawLevel instanceof Level level)) {
                return;
            }
            DelayedDropSweep sweep = ACTIVE_DROP_SWEEPS.get(player.getUUID());
            if (sweep == null) return;

            int removed = discardItemEntities(level, sweep.box);
            sweep.totalRemoved += removed;
            // Keep sweeping for 30 more ticks after completion to catch triggerRedstoneUpdate() drops.
            sweep.remainingTicks = Math.max(sweep.remainingTicks, 30);
            LOGGER.info("[UnboundPrefab] Post-build drop sweep for '{}': removed={} now (extending tick sweep for 30 ticks)",
                    rawId, removed);
        } catch (Throwable t) {
            LOGGER.warn("[UnboundPrefab] Failed post-build drop sweep: {}", t.toString());
        }
    }

    public static void tickDelayedDropSweeps() {
        if (ACTIVE_DROP_SWEEPS.isEmpty()) return;
        var it = ACTIVE_DROP_SWEEPS.entrySet().iterator();
        while (it.hasNext()) {
            DelayedDropSweep sweep = it.next().getValue();
            if (sweep == null || sweep.level == null || sweep.level.isClientSide()) {
                it.remove();
                continue;
            }
            try {
                sweep.totalRemoved += discardItemEntities(sweep.level, sweep.box);
            } catch (Throwable ignored) {
            }
            sweep.remainingTicks--;
            if (sweep.remainingTicks <= 0) {
                LOGGER.info("[UnboundPrefab] Delayed drop sweep finished for '{}': totalRemoved={} stray item entities",
                        sweep.constructionId, sweep.totalRemoved);
                it.remove();
            }
        }
    }

    private static int discardItemEntities(Level level, AABB box) {
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box);
        int count = 0;
        for (ItemEntity item : items) {
            if (item != null && !item.isRemoved()) {
                item.discard();
                count++;
            }
        }
        return count;
    }

    private static int facingToRotationSteps(Direction facing) {
        if (facing == null) return 0;
        return switch (facing) {
            case SOUTH -> 0;
            case EAST -> 1;
            case NORTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }
}
