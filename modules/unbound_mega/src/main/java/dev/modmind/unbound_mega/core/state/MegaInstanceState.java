package dev.modmind.unbound_mega.core.state;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;

/** Immutable value for a single global project. No player-specific ownership. */
public record MegaInstanceState(boolean unlocked, int currentStage, Map<ResourceLocation, Long> deliveredMaterials,
                                Map<UUID, ContributorRecord> contributors, List<GlobalPos> linkedElevators,
                                List<GlobalPos> linkedReceivers) {
    static final MegaInstanceState EMPTY = new MegaInstanceState(false, 0, Map.of(), Map.of(), List.of(), List.of());

    public MegaInstanceState {
        if (currentStage < 0 || deliveredMaterials.values().stream().anyMatch(v -> v < 0)) {
            throw new IllegalArgumentException("negative progress");
        }
        deliveredMaterials = Map.copyOf(deliveredMaterials);
        contributors = Map.copyOf(contributors);
        linkedElevators = List.copyOf(linkedElevators);
        linkedReceivers = List.copyOf(linkedReceivers);
    }

    public record ContributorRecord(String name, long score) {
        public ContributorRecord {
            if (name.isBlank() || name.length() > 32 || score < 0) throw new IllegalArgumentException("invalid contribution");
        }
    }
}
