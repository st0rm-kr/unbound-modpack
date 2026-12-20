package dev.modmind.unbound_mega_api.journal;

import java.util.List;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Immutable, server-wide journal data. The provider determines the presentation order. */
public record MegaJournalSnapshot(List<Entry> entries) {
    public MegaJournalSnapshot {
        entries = List.copyOf(entries);
    }

    public static MegaJournalSnapshot empty() {
        return new MegaJournalSnapshot(List.of());
    }

    /** currentStage counts completed stages, starting at zero. */
    public record Entry(ResourceLocation id, String category, int order, ResourceLocation icon,
                        String titleKey, String summaryKey, String mechanicsKey, String accessKey,
                        boolean unlocked, int currentStage, int totalStages,
                        List<Material> missing, List<Contributor> contributors) {
        public Entry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(category, "category");
            Objects.requireNonNull(icon, "icon");
            Objects.requireNonNull(titleKey, "titleKey");
            Objects.requireNonNull(summaryKey, "summaryKey");
            Objects.requireNonNull(mechanicsKey, "mechanicsKey");
            Objects.requireNonNull(accessKey, "accessKey");
            if (currentStage < 0 || currentStage > totalStages) {
                throw new IllegalArgumentException("currentStage must be in [0, totalStages]");
            }
            missing = List.copyOf(missing);
            contributors = List.copyOf(contributors);
        }
    }

    public record Material(ResourceLocation item, long count) {
        public Material {
            Objects.requireNonNull(item, "item");
            if (count < 0) throw new IllegalArgumentException("negative missing count");
        }
    }

    public record Contributor(String name, long score) {
        public Contributor {
            Objects.requireNonNull(name, "name");
            if (score < 0) throw new IllegalArgumentException("negative contribution score");
        }
    }
}
