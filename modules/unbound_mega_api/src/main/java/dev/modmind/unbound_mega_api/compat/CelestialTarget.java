package dev.modmind.unbound_mega_api.compat;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** Discovery-independent catalog data. A target need not have a landable dimension. */
public record CelestialTarget(ResourceLocation id, ResourceLocation systemId, TargetKind kind,
                              String displayNameKey, Optional<ResourceLocation> hostDimension,
                              String textureHint, double orbitRadius, float gravity, boolean defaultDiscovered) {
    public CelestialTarget {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(systemId, "systemId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(displayNameKey, "displayNameKey");
        Objects.requireNonNull(hostDimension, "hostDimension");
        Objects.requireNonNull(textureHint, "textureHint");
    }
}
