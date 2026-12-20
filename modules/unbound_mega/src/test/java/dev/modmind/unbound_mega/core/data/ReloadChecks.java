package dev.modmind.unbound_mega.core.data;

import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;

public final class ReloadChecks {
    private static final PreparableReloadListener.PreparationBarrier BARRIER = new PreparableReloadListener.PreparationBarrier() {
        @Override public <T> CompletableFuture<T> wait(T value) { return CompletableFuture.completedFuture(value); }
    };

    private static void reload(MegaDefinitions listener, ResourceManager resources) {
        listener.reload(BARRIER, resources, InactiveProfiler.INSTANCE, InactiveProfiler.INSTANCE,
                Runnable::run, Runnable::run).join();
    }

    public static boolean run(MegastructureDef fixture) throws Exception {
        var data = new AtomicReference<List<MegastructureDef>>();
        var items = Set.of("minecraft:iron_block", "minecraft:glass", "minecraft:gold_block", "minecraft:spyglass");
        var listener = new MegaDefinitions(data::set, new DefinitionReader(id -> items.contains(id.toString())));
        var path = Path.of(ReloadChecks.class.getResource("/phase0/pack.mcmeta").toURI()).getParent();
        var info = new PackLocationInfo("phase0", Component.literal("phase0"), PackSource.WORLD, Optional.empty());
        try (var manager = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(new PathPackResources(info, path)))) {
            reload(listener, manager);
            if (!data.get().equals(List.of(fixture))) return false;
            var previous = data.get();
            // Simulate a missing registry entry, keeping the last successful batch untouched.
            var invalid = new MegaDefinitions(data::set, new DefinitionReader(id -> !id.getPath().equals("glass")));
            try {
                reload(invalid, manager);
                return false;
            } catch (CompletionException expected) {
                if (!(expected.getCause() instanceof IllegalArgumentException) || data.get() != previous) return false;
            }
            reload(listener, ResourceManager.Empty.INSTANCE);
            if (!data.get().isEmpty()) return false;
            reload(listener, manager);
            return data.get().equals(previous);
        }
    }
}
