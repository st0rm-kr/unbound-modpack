package dev.modmind.unbound_mega_api.definition;

import java.util.List;

/** Local coordinates only. The engine maps slotIndex to a world origin. */
public record OrbitalZone(int slotIndex, float gravity, double pressurizedRadius, List<BuildableBox> buildableBoxes) {
    public OrbitalZone {
        buildableBoxes = List.copyOf(buildableBoxes);
        if (slotIndex < 0 || !Float.isFinite(gravity) || gravity < 0
                || !Double.isFinite(pressurizedRadius) || pressurizedRadius < 0) {
            throw new IllegalArgumentException("invalid orbital zone");
        }
    }
}
