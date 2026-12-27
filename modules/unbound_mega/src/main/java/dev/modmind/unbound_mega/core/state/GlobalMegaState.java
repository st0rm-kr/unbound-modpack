package dev.modmind.unbound_mega.core.state;

import dev.modmind.unbound_mega.core.state.MegaInstanceState.ContributorRecord;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import dev.modmind.unbound_mega_api.compat.DysonPort;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Server-thread mutations only. A definition disappearing on reload never erases its save. */
public final class GlobalMegaState extends SavedData implements DysonPort {
    private long sails;
    private final Map<ResourceLocation, Long> nodes = new HashMap<>();

    @Override public long solarSails() { return sails; }
    @Override public long nodeProgress(ResourceLocation node) { return nodes.getOrDefault(node, 0L); }

    @Override
    public void setSolarSails(long count) {
        if (count < 0) throw new IllegalArgumentException("Negative solar sails");
        sails = count;
        setDirty();
    }

    @Override
    public void setNodeProgress(ResourceLocation node, long progress) {
        if (progress < 0) throw new IllegalArgumentException("Negative node progress");
        nodes.put(node, progress);
        setDirty();
    }
    public enum Link { ELEVATOR, RECEIVER }

    private static final Factory<GlobalMegaState> FACTORY = new Factory<>(GlobalMegaState::new, GlobalMegaState::load);
    private final Map<ResourceLocation, MegaInstanceState> instances = new HashMap<>();
    private long revision;
    private final java.util.Set<Integer> sealedSlots = new java.util.HashSet<>();
    private final java.util.Set<Integer> spaceCitySlots = new java.util.HashSet<>();
    private final java.util.Set<Integer> hardScifiSlots = new java.util.HashSet<>();
    private final java.util.Set<Integer> createElevatorSlots = new java.util.HashSet<>();
    private final java.util.Set<BlockPos> overworldDrillAnchors = new java.util.LinkedHashSet<>();
    private final java.util.Set<BlockPos> netherDrillAnchors = new java.util.LinkedHashSet<>();

    public boolean stationSealed(int slot) { return sealedSlots.contains(slot); }
    public void markStationSealed(int slot) {
        if (sealedSlots.add(slot)) setDirty();
    }
    public boolean spaceCityUpgraded(int slot) { return spaceCitySlots.contains(slot); }
    public void markSpaceCityUpgraded(int slot) {
        if (spaceCitySlots.add(slot)) setDirty();
    }
    public boolean hardScifiUpgraded(int slot) { return hardScifiSlots.contains(slot); }
    public void markHardScifiUpgraded(int slot) {
        if (hardScifiSlots.add(slot)) setDirty();
    }
    public boolean createElevatorsUpgraded(int slot) { return createElevatorSlots.contains(slot); }
    public void markCreateElevatorsUpgraded(int slot) {
        if (createElevatorSlots.add(slot)) setDirty();
    }
    public java.util.Set<BlockPos> overworldDrillAnchors() { return java.util.Collections.unmodifiableSet(overworldDrillAnchors); }
    public java.util.Set<BlockPos> netherDrillAnchors() { return java.util.Collections.unmodifiableSet(netherDrillAnchors); }
    public void registerDrillAnchor(ResourceKey<net.minecraft.world.level.Level> dim, BlockPos pos) {
        if (dim == net.minecraft.world.level.Level.OVERWORLD) {
            if (overworldDrillAnchors.add(pos.immutable())) setDirty();
        } else if (dim == net.minecraft.world.level.Level.NETHER) {
            if (netherDrillAnchors.add(pos.immutable())) setDirty();
        }
    }
    public void unregisterDrillAnchor(ResourceKey<net.minecraft.world.level.Level> dim, BlockPos pos) {
        if (dim == net.minecraft.world.level.Level.OVERWORLD) {
            if (overworldDrillAnchors.remove(pos)) setDirty();
        } else if (dim == net.minecraft.world.level.Level.NETHER) {
            if (netherDrillAnchors.remove(pos)) setDirty();
        }
    }
    private final java.util.Set<ResourceLocation> discoveredTargets = new java.util.LinkedHashSet<>(java.util.Set.of(ResourceLocation.parse("unbound:earth")));
    private final java.util.Map<ResourceLocation, CommissionedProject> projects = new java.util.LinkedHashMap<>();
    private ResourceLocation focusedProject;

    public java.util.Set<ResourceLocation> discoveredTargets() { return java.util.Collections.unmodifiableSet(discoveredTargets); }
    public java.util.Collection<CommissionedProject> projects() { return java.util.Collections.unmodifiableCollection(projects.values()); }
    public boolean commissioned(ResourceLocation id) { return projects.containsKey(id); }
    public ResourceLocation focusedProject() { return focusedProject; }
    public void discover(ResourceLocation id) {
        if (discoveredTargets.add(id)) changed();
    }
    private void changed() { revision++; setDirty(); }
    public void toggleFocus(ResourceLocation id) {
        if (id.equals(focusedProject)) {
            focusedProject = null;
            changed();
        } else focus(id);
    }
    public void focus(ResourceLocation id) {
        if (commissioned(id) && !id.equals(focusedProject)) { focusedProject = id; changed(); }
    }
    public boolean commission(CommissionedProject project) {
        if (!dev.modmind.unbound_mega_api.definition.BlueprintCompliance.isAllowed(project.targetKind(), project.orbitRole(), project.blueprintType())
                || commissioned(project.id()) || projects.values().stream().anyMatch(other -> other.zoneIndex() == project.zoneIndex()
                || other.targetId().equals(project.targetId()) && (other.blueprintType().equals(project.blueprintType())
                || other.orbitRole() == project.orbitRole()))) return false;
        projects.put(project.id(), project);
        unlock(project.id());
        focus(project.id());
        return true;
    }

    public static GlobalMegaState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "unbound_mega_global");
    }

    public long revision() { return revision; }

    public MegaInstanceState view(ResourceLocation id) {
        return instances.getOrDefault(id, MegaInstanceState.EMPTY);
    }

    private void update(ResourceLocation id, MegaInstanceState value) {
        instances.put(id, value);
        revision++;
        setDirty();
    }

    public boolean unlock(ResourceLocation id) {
        var old = view(id);
        if (old.unlocked()) return false;
        update(id, new MegaInstanceState(true, old.currentStage(), old.deliveredMaterials(), old.contributors(),
                old.linkedElevators(), old.linkedReceivers()));
        return true;
    }

    /** Record only confirmed material deliveries. No inventory access or automatic stage advancement. */
    public long recordDelivery(MegastructureDef def, ResourceLocation item, long count, UUID player, String name) {
        var old = view(def.id());
        if (!old.unlocked() || count <= 0 || old.currentStage() >= def.stages().size()) return 0;
        long required = def.stages().get(old.currentStage()).requirements().stream()
                .filter(r -> r.item().equals(item)).mapToLong(r -> r.count()).findFirst().orElse(0);
        long prior = old.deliveredMaterials().getOrDefault(item, 0L);
        long accepted = Math.min(count, required - prior);
        if (accepted <= 0) return 0;
        var deliveries = new HashMap<>(old.deliveredMaterials());
        deliveries.put(item, prior + accepted);
        var contributors = new HashMap<>(old.contributors());
        long score = contributors.containsKey(player) ? contributors.get(player).score() : 0;
        contributors.put(player, new ContributorRecord(name, Math.addExact(score, accepted)));
        update(def.id(), new MegaInstanceState(true, old.currentStage(), deliveries, contributors,
                old.linkedElevators(), old.linkedReceivers()));
        return accepted;
    }

    /** Operator supplies are never attributed to real contributors. */
    public boolean completeDebugStage(MegastructureDef def, int index, java.util.function.IntPredicate place) {
        var old = view(def.id());
        if (!old.unlocked() || index != old.currentStage() || index >= def.stages().size()) return false;
        var supplies = new HashMap<>(old.deliveredMaterials());
        for (var req : def.stages().get(index).requirements()) supplies.put(req.item(), req.count());
        if (!place.test(index)) return false;
        update(def.id(), new MegaInstanceState(true, index, supplies, old.contributors(),
                old.linkedElevators(), old.linkedReceivers()));
        return recordCompletedStage(def, index + 1);
    }

    /** Explicit persistence hook for a completed stage. No construction is performed here. */
    public boolean recordCompletedStage(MegastructureDef def, int stage) {
        var old = view(def.id());
        if (!old.unlocked() || stage <= 0 || stage != old.currentStage() + 1 || stage > def.stages().size()) return false;
        for (var material : def.stages().get(stage - 1).requirements()) {
            if (old.deliveredMaterials().getOrDefault(material.item(), 0L) < material.count()) return false;
        }
        if (stage >= def.stages().size() && def.id().equals(focusedProject)) {
            focusedProject = null;
        }
        update(def.id(), new MegaInstanceState(true, stage, Map.of(), old.contributors(),
                old.linkedElevators(), old.linkedReceivers()));
        return true;
    }

    public boolean setLinked(ResourceLocation id, Link kind, GlobalPos location, boolean linked) {
        var old = view(id);
        boolean elevator = kind == Link.ELEVATOR;
        var links = new ArrayList<>(elevator ? old.linkedElevators() : old.linkedReceivers());
        GlobalPos frozen = GlobalPos.of(location.dimension(), location.pos().immutable());
        if (links.contains(frozen) == linked) return false;
        if (linked) links.add(frozen);
        else links.remove(frozen);
        update(id, new MegaInstanceState(old.unlocked(), old.currentStage(), old.deliveredMaterials(), old.contributors(),
                elevator ? links : old.linkedElevators(), elevator ? old.linkedReceivers() : links));
        return true;
    }

    private long capacitor;
    public long capacitor() { return capacitor; }
    public void charge(int power) {
        if (power <= 0 || capacitor >= 500_000_000L) return;
        capacitor = Math.min(500_000_000L, capacitor + power);
        setDirty();
    }
    public boolean draw(int cost) {
        if (cost < 0 || capacitor < cost) return false;
        capacitor -= cost;
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag root, HolderLookup.Provider registries) {
        root.putLong("orbitalFE", capacitor);
        root.putIntArray("sealedSlots4C", sealedSlots.stream().mapToInt(Integer::intValue).toArray());
        root.putIntArray("spaceCityV6Slots", spaceCitySlots.stream().mapToInt(Integer::intValue).toArray());
        root.putIntArray("hardScifiV7Slots", hardScifiSlots.stream().mapToInt(Integer::intValue).toArray());
        root.putIntArray("createElevatorV1Slots", createElevatorSlots.stream().mapToInt(Integer::intValue).toArray());
        root.putLongArray("overworldDrillAnchors", overworldDrillAnchors.stream().mapToLong(BlockPos::asLong).toArray());
        root.putLongArray("netherDrillAnchors", netherDrillAnchors.stream().mapToLong(BlockPos::asLong).toArray());
        var targets = new CompoundTag();
        discoveredTargets.forEach(id -> targets.putBoolean(id.toString(), true));
        root.put("discoveredTargets", targets);
        var list = new net.minecraft.nbt.ListTag();
        projects.values().forEach(project -> list.add(project.save()));
        root.put("projects", list);
        if (focusedProject != null) root.putString("focus", focusedProject.toString());
        CompoundTag all = new CompoundTag();
        instances.forEach((id, value) -> {
            CompoundTag data = new CompoundTag();
            data.putBoolean("unlocked", value.unlocked());
            data.putInt("currentStage", value.currentStage());
            CompoundTag items = new CompoundTag();
            value.deliveredMaterials().forEach((item, count) -> items.putLong(item.toString(), count));
            data.put("deliveredMaterials", items);
            CompoundTag people = new CompoundTag();
            value.contributors().forEach((uuid, record) -> {
                CompoundTag entry = new CompoundTag();
                entry.putString("name", record.name());
                entry.putLong("score", record.score());
                people.put(uuid.toString(), entry);
            });
            data.put("contributors", people);
            data.put("linkedElevators", writeLinks(value.linkedElevators()));
            data.put("linkedReceivers", writeLinks(value.linkedReceivers()));
            all.put(id.toString(), data);
        });
        root.putLong("solarSails", sails);
        CompoundTag progress = new CompoundTag();
        nodes.forEach((node, value) -> progress.putLong(node.toString(), value));
        root.put("dysonNodes", progress);
        root.put("instances", all);
        return root;
    }

    private static ListTag writeLinks(List<GlobalPos> links) {
        ListTag result = new ListTag();
        for (GlobalPos link : links) {
            CompoundTag entry = new CompoundTag();
            entry.putString("dimension", link.dimension().location().toString());
            entry.putLong("pos", link.pos().asLong());
            result.add(entry);
        }
        return result;
    }

    public static GlobalMegaState load(CompoundTag root, HolderLookup.Provider registries) {
        GlobalMegaState state = new GlobalMegaState();
        state.capacitor = Math.clamp(root.getLong("orbitalFE"), 0L, 500_000_000L);
        for (int slot : root.getIntArray("sealedSlots4C")) state.sealedSlots.add(slot);
        for (int slot : root.getIntArray("spaceCityV6Slots")) state.spaceCitySlots.add(slot);
        for (int slot : root.getIntArray("hardScifiV7Slots")) state.hardScifiSlots.add(slot);
        for (int slot : root.getIntArray("createElevatorV1Slots")) state.createElevatorSlots.add(slot);
        for (long packed : root.getLongArray("overworldDrillAnchors")) state.overworldDrillAnchors.add(BlockPos.of(packed));
        for (long packed : root.getLongArray("netherDrillAnchors")) state.netherDrillAnchors.add(BlockPos.of(packed));
        root.getCompound("discoveredTargets").getAllKeys().forEach(key -> state.discoveredTargets.add(ResourceLocation.parse(key)));
        for (var entry : root.getList("projects", 10)) {
            var project = CommissionedProject.load((CompoundTag) entry);
            state.projects.put(project.id(), project);
        }
        if (root.contains("focus")) state.focusedProject = ResourceLocation.tryParse(root.getString("focus"));
        state.sails = root.getLong("solarSails");
        CompoundTag progress = root.getCompound("dysonNodes");
        for (String key : progress.getAllKeys()) state.nodes.put(ResourceLocation.parse(key), progress.getLong(key));
        CompoundTag all = root.getCompound("instances");
        for (String id : all.getAllKeys()) {
            CompoundTag data = all.getCompound(id);
            Map<ResourceLocation, Long> delivered = new HashMap<>();
            CompoundTag items = data.getCompound("deliveredMaterials");
            for (String item : items.getAllKeys()) delivered.put(ResourceLocation.parse(item), items.getLong(item));
            Map<UUID, ContributorRecord> records = new HashMap<>();
            CompoundTag people = data.getCompound("contributors");
            for (String uuid : people.getAllKeys()) {
                CompoundTag entry = people.getCompound(uuid);
                records.put(UUID.fromString(uuid), new ContributorRecord(entry.getString("name"), entry.getLong("score")));
            }
            state.instances.put(ResourceLocation.parse(id), new MegaInstanceState(data.getBoolean("unlocked"),
                    data.getInt("currentStage"), delivered, records, readLinks(data, "linkedElevators"), readLinks(data, "linkedReceivers")));
        }
        return state;
    }

    private static List<GlobalPos> readLinks(CompoundTag data, String key) {
        ListTag links = data.getList(key, Tag.TAG_COMPOUND);
        List<GlobalPos> result = new ArrayList<>();
        for (int i = 0; i < links.size(); i++) {
            CompoundTag entry = links.getCompound(i);
            var dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(entry.getString("dimension")));
            result.add(GlobalPos.of(dimension, BlockPos.of(entry.getLong("pos"))));
        }
        return result;
    }
}
