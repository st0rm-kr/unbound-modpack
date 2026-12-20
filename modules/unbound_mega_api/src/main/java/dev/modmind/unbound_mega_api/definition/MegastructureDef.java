package dev.modmind.unbound_mega_api.definition;

import dev.modmind.unbound_mega_api.compat.UnlockCondition;
import java.util.List;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Unresolved data-pack IDs. Resource lookup, loading and state belong to the engine. */
public record MegastructureDef(ResourceLocation id, ResourceLocation type, int tier, String category,
                               ResourceLocation hostBody, ResourceLocation hostDimension,
                               SpaceAnchor spaceAnchor, UnlockCondition unlock, OrbitalZone zone,
                               SkyboxProfile skybox, List<StageSpec> stages,
                               BehaviorConfig behaviorConfig, JournalSpec journal) {
    public MegastructureDef {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(hostBody, "hostBody");
        Objects.requireNonNull(hostDimension, "hostDimension");
        Objects.requireNonNull(spaceAnchor, "spaceAnchor");
        Objects.requireNonNull(unlock, "unlock");
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(skybox, "skybox");
        Objects.requireNonNull(behaviorConfig, "behaviorConfig");
        Objects.requireNonNull(journal, "journal");
        stages = List.copyOf(stages);
        if (tier < 1) throw new IllegalArgumentException("tier must be positive");
        for (int i = 0; i < stages.size(); i++) {
            if (stages.get(i).stage() != i + 1) throw new IllegalArgumentException("expected stage " + (i + 1));
        }
    }
}
