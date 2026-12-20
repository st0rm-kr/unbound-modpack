package dev.modmind.unbound_mega_api.definition;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Space dimension ID, orbital geometry and docking distance in blocks. */
public record SpaceAnchor(ResourceLocation spaceDimension, double orbitRadius, double orbitSpeed, double dockRadius) {
    public SpaceAnchor {
        Objects.requireNonNull(spaceDimension, "spaceDimension");
        if (!Double.isFinite(orbitRadius) || orbitRadius < 0 || !Double.isFinite(orbitSpeed)
                || !Double.isFinite(dockRadius) || dockRadius < 0) {
            throw new IllegalArgumentException("invalid orbit or docking radius");
        }
    }
}
