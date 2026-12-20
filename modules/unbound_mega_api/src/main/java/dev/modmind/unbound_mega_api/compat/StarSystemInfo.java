package dev.modmind.unbound_mega_api.compat;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** A catalog entry for a star system or a synthetic vent or rift domain. */
public record StarSystemInfo(ResourceLocation id, String displayNameKey, TargetKind domainKind, int order) {
    public StarSystemInfo {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayNameKey, "displayNameKey");
        Objects.requireNonNull(domainKind, "domainKind");
    }
}
