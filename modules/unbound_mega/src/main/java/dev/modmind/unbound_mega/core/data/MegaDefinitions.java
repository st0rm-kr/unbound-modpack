package dev.modmind.unbound_mega.core.data;

import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class MegaDefinitions extends SimplePreparableReloadListener<List<MegastructureDef>> {
    private static final FileToIdConverter FILES = FileToIdConverter.json("unbound_mega/megastructures");
    private final Consumer<List<MegastructureDef>> prepared;
    private final DefinitionReader parser;

    public MegaDefinitions(Consumer<List<MegastructureDef>> prepared) {
        this(prepared, new DefinitionReader(BuiltInRegistries.ITEM::containsKey));
    }

    MegaDefinitions(Consumer<List<MegastructureDef>> prepared, DefinitionReader parser) {
        this.prepared = prepared;
        this.parser = parser;
    }

    @Override
    protected List<MegastructureDef> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<MegastructureDef> batch = new ArrayList<>();
        FILES.listMatchingResources(manager).forEach((file, resource) -> {
            try (var in = resource.openAsReader()) {
                batch.add(parser.read(FILES.fileToId(file), in));
            } catch (IOException | RuntimeException error) {
                throw new IllegalArgumentException("Invalid megastructure " + file + " in " + resource.sourcePackId(), error);
            }
        });
        return validate(batch);
    }

    public static List<MegastructureDef> validate(Collection<MegastructureDef> batch) {
        OrbitalZones zones = new OrbitalZones();
        Set<ResourceLocation> ids = new HashSet<>();
        // Budget for the largest possible next-stage snapshot, incl. five UTF-8 names per entry.
        long wireBytes = 8;
        for (var def : batch) {
            if (!ids.add(def.id())) throw new IllegalArgumentException("duplicate id " + def.id());
            try {
                zones.reserve(def);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid zone for " + def.id() + ": " + e.getMessage(), e);
            }
            wireBytes += 2048L + 176L * def.stages().stream().mapToInt(s -> s.requirements().size()).max().orElseThrow();
        }
        if (wireBytes > 1_000_000) throw new IllegalArgumentException("journal would exceed the clientbound payload budget");
        return batch.stream().sorted(Comparator.comparingInt((MegastructureDef d) -> d.journal().order())
                .thenComparing(MegastructureDef::id)).toList();
    }

    @Override
    protected void apply(List<MegastructureDef> batch, ResourceManager manager, ProfilerFiller profiler) {
        prepared.accept(batch);
    }
}
