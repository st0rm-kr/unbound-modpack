package dev.modmind.unbound_mega_api.compat;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Data-driven trigger, e.g. server_any_player / landed_or_discovered / a body ID. */
public record UnlockCondition(String mode, String condition, ResourceLocation target) {
    public UnlockCondition {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(target, "target");
    }
}
