package dev.modmind.unbound_mega_api.definition;

import net.minecraft.core.BlockPos;

/** Inclusive deck corners, relative to the zone origin. Freeze mutable block positions on entry. */
public record BuildableBox(BlockPos min, BlockPos max) {
    public BuildableBox {
        min = min.immutable();
        max = max.immutable();
        if (min.getX() > max.getX() || min.getY() > max.getY() || min.getZ() > max.getZ()) {
            throw new IllegalArgumentException("inverted buildable box");
        }
    }
}
