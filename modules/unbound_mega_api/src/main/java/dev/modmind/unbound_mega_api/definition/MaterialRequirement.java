package dev.modmind.unbound_mega_api.definition;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

public record MaterialRequirement(ResourceLocation item, long count) {
    public MaterialRequirement {
        Objects.requireNonNull(item, "item");
        if (count <= 0) throw new IllegalArgumentException("material count must be positive");
    }
}
