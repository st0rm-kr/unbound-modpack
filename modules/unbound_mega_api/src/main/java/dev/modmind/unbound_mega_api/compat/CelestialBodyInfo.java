package dev.modmind.unbound_mega_api.compat;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A body in space can lack a landable destination dimension. */
public record CelestialBodyInfo(ResourceLocation id, ResourceKey<Level> space,
                                Optional<ResourceKey<Level>> dimension, Vec3 center, double radius) {
    public CelestialBodyInfo {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(space, "space");
        Objects.requireNonNull(dimension, "dimension");
        Objects.requireNonNull(center, "center");
        if (!Double.isFinite(radius) || radius < 0) throw new IllegalArgumentException("invalid body radius");
    }
}
