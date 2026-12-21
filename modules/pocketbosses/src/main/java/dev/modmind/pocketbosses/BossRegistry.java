package dev.modmind.pocketbosses;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.fml.ModList;

public final class BossRegistry extends SimpleJsonResourceReloadListener {
    public static final List<BossDefinition> BUILTINS = Arrays.stream(Signature.values()).map(s ->
        BossDefinition.create(s.entity.getNamespace(),s.entity,s.key(),s.hover?26:32,s.hover?4.5:4,s.hover?2:4,0.32,s.cooldown)).toList();
    private static volatile List<BossDefinition> overrides = List.of();
    private static volatile Map<ResourceLocation,BossDefinition> active = Map.of();

    public BossRegistry() { super(new Gson(),"pocket_bosses"); }
    public static Map<ResourceLocation,BossDefinition> active() { return active; }

    public static Map<ResourceLocation,BossDefinition> select(Collection<BossDefinition> entries,
            Predicate<String> loaded, Predicate<ResourceLocation> registered) {
        var result = new LinkedHashMap<ResourceLocation,BossDefinition>();
        for (var d: entries) {
            if (("minecraft".equals(d.sourceModId()) || loaded.test(d.sourceModId())) && registered.test(d.entityId()))
                result.put(d.entityId(),d);
        }
        return Collections.unmodifiableMap(result);
    }
    public static void refresh() {
        var all = new LinkedHashMap<ResourceLocation,BossDefinition>();
        BUILTINS.forEach(d -> all.put(d.entityId(),d));
        overrides.forEach(d -> all.put(d.entityId(),d));
        var registry = BuiltInRegistries.ENTITY_TYPE;
        if (Config.TAGS.get()) {
            for (String ns: List.of("c","neoforge")) {
                var tag = TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.fromNamespaceAndPath(ns,"bosses"));
                for (var holder: registry.getTagOrEmpty(tag)) {
                    var id = registry.getKey(holder.value());
                    if (id != null && !id.getNamespace().equals(ModMindEntry.MOD_ID))
                        all.computeIfAbsent(id,k -> BossDefinition.create(k.getNamespace(),k,"",28,4,3,.32,0));
                }
            }
        }
        active = select(all.values(),id -> ModList.get().isLoaded(id),registry::containsKey);
        LogUtils.getLogger().info("Pocket Bosses activated {} entries: {}",active.size(),active.keySet());
    }
    @Override protected void apply(Map<ResourceLocation,JsonElement> files,ResourceManager manager,ProfilerFiller profiler) {
        var parsed = new ArrayList<BossDefinition>();
        new TreeMap<>(files).forEach((path,json) -> {
            try { parsed.add(BossDefinition.CODEC.parse(JsonOps.INSTANCE,json).getOrThrow()); }
            catch (RuntimeException ex) { LogUtils.getLogger().warn("Invalid pocket_bosses file {}: {}",path,ex.getMessage()); }
        });
        overrides = List.copyOf(parsed);
    }
}
