package dev.modmind.unbound_mega_api.registry;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** Engine-owned registry keyed by MegastructureType.typeId(). Duplicate IDs must be rejected. */
public interface MegastructureTypeRegistry {
    void register(MegastructureType type);
    Optional<MegastructureType> find(ResourceLocation typeId);
}
