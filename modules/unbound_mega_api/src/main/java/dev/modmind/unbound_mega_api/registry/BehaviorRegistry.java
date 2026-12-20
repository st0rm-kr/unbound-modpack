package dev.modmind.unbound_mega_api.registry;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** Engine-owned registry of reusable behavior hooks. Duplicate IDs must be rejected. */
public interface BehaviorRegistry {
    void register(ResourceLocation id, MegaBehavior behavior);
    Optional<MegaBehavior> find(ResourceLocation id);
}
