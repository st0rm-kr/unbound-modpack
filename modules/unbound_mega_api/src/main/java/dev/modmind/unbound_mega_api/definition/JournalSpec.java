package dev.modmind.unbound_mega_api.definition;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Static journal metadata from the definition. The provider adds the title and progress. */
public record JournalSpec(int order, ResourceLocation icon, String summaryKey, String mechanicsKey, String accessKey) {
    public JournalSpec {
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(summaryKey, "summaryKey");
        Objects.requireNonNull(mechanicsKey, "mechanicsKey");
        Objects.requireNonNull(accessKey, "accessKey");
    }
}
