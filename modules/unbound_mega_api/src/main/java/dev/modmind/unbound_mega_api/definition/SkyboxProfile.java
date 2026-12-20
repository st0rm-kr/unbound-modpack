package dev.modmind.unbound_mega_api.definition;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Pure display parameters. beamColor uses the data-pack #RRGGBB format. */
public record SkyboxProfile(ResourceLocation preset, ResourceLocation planetTexture, double planetScale,
                            double rotationSpeed, boolean hasExtractionBeam, String beamColor) {
    public SkyboxProfile {
        Objects.requireNonNull(preset, "preset");
        Objects.requireNonNull(planetTexture, "planetTexture");
        if (!Double.isFinite(planetScale) || planetScale <= 0 || !Double.isFinite(rotationSpeed)) {
            throw new IllegalArgumentException("invalid planet scale or rotation");
        }
        if (!beamColor.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("expected #RRGGBB");
    }
}
