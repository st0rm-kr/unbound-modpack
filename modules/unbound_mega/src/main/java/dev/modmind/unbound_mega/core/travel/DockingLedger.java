package dev.modmind.unbound_mega.core.travel;

import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class DockingLedger extends SavedData {
    private final CompoundTag entries;

    public DockingLedger(CompoundTag tag) { entries = tag.getCompound("berths").copy(); }

    public static DockingLedger get(MinecraftServer server) {
        Factory<DockingLedger> factory = new Factory<>(() -> new DockingLedger(new CompoundTag()),
                (tag, lookup) -> new DockingLedger(tag));
        return server.overworld().getDataStorage().computeIfAbsent(factory, "unbound_mega_docks");
    }

    private String key(UUID pilot, String station) {
        String legacy=pilot.toString();
        return station.equals(entries.getCompound(legacy).getString("station")) ? legacy : legacy+"|"+station;
    }

    public CompoundTag berth(UUID pilot, String station) {
        return entries.getCompound(key(pilot,station)).copy();
    }

    public String displayForm(UUID pilot, String station) {
        return entries.getCompound(key(pilot,station)).getString("form");
    }

    public boolean reserve(UUID pilot, CompoundTag record) {
        String station=record.getString("station");
        if (station.isEmpty() || entries.contains(key(pilot,station))) return false;
        entries.put(pilot+"|"+station,record.copy());
        setDirty();
        return true;
    }

    public void release(UUID pilot, String station) {
        entries.remove(key(pilot,station));
        setDirty();
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.put("berths", entries.copy());
        return tag;
    }
}
