package dev.modmind.unbound_mega_api.compat;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Transient server-side docking handle. Do not persist the live entity or put it into a journal snapshot. */
public record PilotedShipInfo(Entity ship, ResourceKey<Level> space, Vec3 position,
                              Optional<ResourceLocation> nearestBody) {
    public PilotedShipInfo {
        Objects.requireNonNull(ship, "ship");
        Objects.requireNonNull(space, "space");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(nearestBody, "nearestBody");
    }
}
