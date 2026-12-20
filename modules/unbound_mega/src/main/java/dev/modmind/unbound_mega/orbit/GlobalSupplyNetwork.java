package dev.modmind.unbound_mega.orbit;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class GlobalSupplyNetwork extends SavedData {
    public record Entry(GlobalPos pos, String name, boolean beacon) {}
    private final Map<GlobalPos,Entry> entries = new LinkedHashMap<>();
    private final Map<String,it.unimi.dsi.fastutil.longs.LongOpenHashSet> placed=new HashMap<>();
    void protect(ServerLevel world,BlockPos pos,boolean add) {
        var positions=placed.computeIfAbsent(world.dimension().location().toString(),key -> new it.unimi.dsi.fastutil.longs.LongOpenHashSet());
        if (add ? positions.add(pos.asLong()) : positions.remove(pos.asLong())) setDirty();
    }
    boolean protectedAt(ServerLevel world,BlockPos pos) {
        var positions=placed.get(world.dimension().location().toString());
        return positions!=null && positions.contains(pos.asLong());
    }
    public static GlobalSupplyNetwork get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(new Factory<>(GlobalSupplyNetwork::new,
                GlobalSupplyNetwork::load),"unbound_mega_surface");
    }
    public Collection<Entry> entries() { return List.copyOf(entries.values()); }
    void register(Entry entry) { if (!entry.equals(entries.put(entry.pos(),entry))) setDirty(); }
    void remove(GlobalPos pos) { if (entries.remove(pos) != null) setDirty(); }
    private static GlobalSupplyNetwork load(CompoundTag root,HolderLookup.Provider lookup) {
        var network = new GlobalSupplyNetwork();
        var placed=root.getCompound("placed");
        for (var dim : placed.getAllKeys()) network.placed.put(dim,new it.unimi.dsi.fastutil.longs.LongOpenHashSet(placed.getLongArray(dim)));
        for (var value : root.getList("ports",10)) {
            var tag = (CompoundTag)value;
            var dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dim")));
            var key = GlobalPos.of(dim,BlockPos.of(tag.getLong("pos")));
            network.entries.put(key,new Entry(key,tag.getString("label"),tag.getBoolean("beacon")));
        }
        return network;
    }
    public CompoundTag save(CompoundTag root,HolderLookup.Provider lookup) {
        var list = new ListTag();
        for (var entry : entries.values()) {
            var tag = new CompoundTag();
            tag.putString("dim",entry.pos.dimension().location().toString());
            tag.putLong("pos",entry.pos.pos().asLong());
            tag.putString("label",entry.name);
            tag.putBoolean("beacon",entry.beacon);
            list.add(tag);
        }
        root.put("ports",list);
        var protectedBlocks=new CompoundTag();
        placed.forEach((dim,positions) -> protectedBlocks.putLongArray(dim,positions.toLongArray()));
        root.put("placed",protectedBlocks);
        return root;
    }
}
