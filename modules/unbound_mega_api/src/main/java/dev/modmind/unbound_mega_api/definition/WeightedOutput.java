package dev.modmind.unbound_mega_api.definition;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

public record WeightedOutput(ResourceLocation item, long count, int weight) {
    public WeightedOutput {
        Objects.requireNonNull(item, "item");
        if (count <= 0 || weight <= 0) throw new IllegalArgumentException("count and weight must be positive");
    }
}
