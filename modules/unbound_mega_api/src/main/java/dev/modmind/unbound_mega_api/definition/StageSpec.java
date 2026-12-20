package dev.modmind.unbound_mega_api.definition;

import java.util.List;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** One-based construction stage with a structure template ID. */
public record StageSpec(int stage, String titleKey, ResourceLocation structure, List<MaterialRequirement> requirements) {
    public StageSpec {
        if (stage < 1) throw new IllegalArgumentException("stage must be positive");
        Objects.requireNonNull(titleKey, "titleKey");
        Objects.requireNonNull(structure, "structure");
        requirements = List.copyOf(requirements);
    }
}
