package dev.modmind.unbound_mega_api.compat;

import net.minecraft.resources.ResourceLocation;

/**
 * Single server-wide store. The engine selects the backing adapter or its local fallback.
 * Counts are non-negative. Node progress is the number of completed shell units for that node.
 */
public interface DysonPort {
    long solarSails();
    void setSolarSails(long count);
    long nodeProgress(ResourceLocation nodeId);
    void setNodeProgress(ResourceLocation nodeId, long completedUnits);
}
