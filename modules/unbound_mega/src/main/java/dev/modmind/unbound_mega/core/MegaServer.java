package dev.modmind.unbound_mega.core;

import dev.modmind.unbound_mega.core.UnlockRules.Trigger;
import dev.modmind.unbound_mega.core.data.MegaDefinitions;
import dev.modmind.unbound_mega.core.journal.JournalPayload;
import dev.modmind.unbound_mega.core.journal.JournalSnapshots;
import dev.modmind.unbound_mega.core.state.GlobalMegaState;
import dev.modmind.unbound_mega.core.realm.OrbitalZoneBuilder;
import dev.modmind.unbound_mega.core.type.MegastructureType;
import java.util.function.Function;
import java.util.Objects;
import dev.modmind.unbound_mega.core.type.DysonRing;
import dev.modmind.unbound_mega.core.type.StellarForge;
import dev.modmind.unbound_mega.machine.ForgeProcess;
import dev.modmind.unbound_mega.core.journal.JournalCache;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;
import dev.modmind.unbound_mega_api.compat.DysonPort;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.api.distmarker.Dist;
import dev.modmind.unbound_mega_api.compat.UnboundPort;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import java.util.Collections;
import java.util.List;
import dev.modmind.unbound_mega.core.state.CommissionedProject;
import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega_api.definition.OrbitRole;
import dev.modmind.unbound_mega_api.compat.CelestialTarget;
import net.minecraft.network.chat.Component;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Listeners live for the mod lifetime, world references only for the active server session. */
public final class MegaServer {
    private final UnboundPort port;
    private final Map<ReloadableServerResources, List<MegastructureDef>> batches =
            Collections.synchronizedMap(new WeakHashMap<>());
    private volatile MinecraftServer server;
    private volatile MegaJournalSnapshot published = MegaJournalSnapshot.empty();
    private final OrbitalZoneBuilder zones;
    private DysonPort dyson;
    public final MegastructureType.Registry types = new MegastructureType.Registry();
    private Function<MinecraftServer, DysonPort> dysonFactory = GlobalMegaState::get;
    private GlobalMegaState state;
    private List<MegastructureDef> definitions = List.of();
    private long sentRevision;
    private DysonRing.Reading reading = DysonRing.read(0, null);
    private DysonRing.Reading sentReading;
    private StellarForge.Reading forge = new StellarForge.Reading(false, 0);
    private boolean forgeWorked;

    public void reportForgeWork() { forgeWorked = true; }
    public DysonRing.Reading generation() { return reading; }

    public void sampleDyson() {
        int stage = state.view(DysonRing.ID).currentStage();
        for (var project : state.projects()) if (project.orbitRole()==OrbitRole.EQUATORIAL_DYSON)
            stage = Math.max(stage,state.view(project.id()).currentStage());
        var external = DysonRing.read(stage, dyson);
        var local = DysonRing.read(stage, state);
        if (local.sails() > external.sails() || local.nodes() > external.nodes()) {
            long sails = Math.max(external.sails(), local.sails());
            long nodes = Math.max(external.nodes(), local.nodes());
            reading = DysonRing.read(stage, new dev.modmind.unbound_mega_api.compat.DysonPort() {
                @Override public long solarSails() { return sails; }
                @Override public long nodeProgress(ResourceLocation node) { return nodes; }
                @Override public void setSolarSails(long count) {}
                @Override public void setNodeProgress(ResourceLocation node, long progress) {}
            });
        } else {
            reading = external;
        }
    }

    public MegaServer(UnboundPort port) {
        this.port = port;
        zones = new OrbitalZoneBuilder(this, port);
    }

    public MegaJournalSnapshot snapshot() {
        var active = server;
        if (active != null && active.isSameThread() && state != null) return JournalSnapshots.create(definitions, state, reading, forge);
        return FMLEnvironment.dist == Dist.CLIENT ? JournalCache.snapshot() : published;
    }

    public void bindDyson(Function<MinecraftServer, DysonPort> factory) {
        if (server != null) throw new IllegalStateException("Server already running");
        dysonFactory = Objects.requireNonNull(factory);
    }

    public List<MegastructureDef> definitions() { return definitions; }
    public GlobalMegaState state() { return state; }
    public DysonPort dyson() { return dyson; }
    public OrbitalZoneBuilder zones() { return zones; }
    public UnboundPort port() { return port; }

    public void install() {
        var bus = NeoForge.EVENT_BUS;
        zones.install(bus);
        bus.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent event) ->
                MegaCommands.register(event.getDispatcher(), this));
        bus.addListener(this::prepare);
        bus.addListener(this::start);
        bus.addListener(this::stop);
        bus.addListener(this::reload);
        bus.addListener(EventPriority.LOWEST, this::login);
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) refresh(player);
        });
        bus.addListener(this::syncChanges);
        port.onAnyPlayerTargetDiscovered(this::discovered);
        port.onAnyPlayerBodyReached((player, body) -> explore(player, Trigger.REACHED, body));
        port.onAnyPlayerLanded((player, dimension) -> explore(player, Trigger.LANDED, dimension.location()));
    }

    private void prepare(AddReloadListenerEvent event) {
        var resources = event.getServerResources();
        event.addListener(new MegaDefinitions(defs -> batches.put(resources, defs)));
    }

    private void start(ServerStartingEvent event) {
        server = event.getServer();
        state = GlobalMegaState.get(server);
        try {
            dyson = dysonFactory.apply(server);
            sampleDyson();
        } catch (IllegalStateException | LinkageError incompatible) {
            com.mojang.logging.LogUtils.getLogger().warn("DCP unavailable, using local solar progress", incompatible);
            dyson = state;
            sampleDyson();
        }
        sentRevision = state.revision();
        activate();
        published = JournalSnapshots.create(definitions, state, reading, forge);
    }

    private void activate() {
        // Only a successfully committed reload can replace the server's resource managers.
        zones.release(server);
        forge = new StellarForge.Reading(false, ForgeProcess.availableRecipes());
        bases = batches.getOrDefault(server.getServerResources().managers(), List.of());
        definitions = bases;
        for (var project : state.projects()) {
            var def = Projects.synthesize(bases,project,target(project.targetId()));
            if (def != null) register(def);
        }
        // Reconcile existing saves where base megastructures were completed before commissioning tracking.
        for (var def : bases) {
            if (state.view(def.id()).currentStage() > 0 && !state.commissioned(def.id())) {
                ensureCommissioned(def, new java.util.UUID(0L, 0L));
            }
        }
        for (var player : server.getPlayerList().getPlayers()) refresh(player);
    }

    private void stop(ServerStoppedEvent event) {
        if (event.getServer() != server) return;
        batches.remove(server.getServerResources().managers());
        zones.release(server);
        published = MegaJournalSnapshot.empty();
        dyson = null;
        reading = DysonRing.read(0, null);
        sentReading = null;
        forgeWorked = false;
        forge = new StellarForge.Reading(false, 0);
        definitions = bases = List.of();
        state = null;
        server = null;
    }

    private void reload(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null || event.getPlayerList().getServer() != server) return;
        activate();
        broadcast();
    }

    private void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() != server) return;
        refresh(player);
        if (sentRevision != state.revision()) broadcast();
        else PacketDistributor.sendToPlayer(player, new JournalPayload(JournalSnapshots.create(definitions, state, reading, forge)));
    }

    public void discovered(ServerPlayer player, ResourceLocation body) {
        explore(player, Trigger.DISCOVERED, body);
    }

    public void constellationCompleted(ServerPlayer player, ResourceLocation id) {
        explore(player, Trigger.CONSTELLATION, id);
    }

    private List<MegastructureDef> bases = List.of();

    private CelestialTarget target(ResourceLocation id) {
        return port.listAllTargets().stream().filter(body -> body.id().equals(id)).findFirst().orElse(null);
    }

    private void index(ServerPlayer player) {
        for (var body : port.listAllTargets()) if (body.defaultDiscovered() || port.isTargetDiscovered(player,body.id())) state.discover(body.id());
    }

    private void register(MegastructureDef def) {
        var next = new java.util.ArrayList<>(definitions);
        next.removeIf(old -> old.id().equals(def.id()));
        next.add(def);
        definitions = List.copyOf(next);
    }

    public static OrbitRole defaultOrbit(MegastructureDef def) {
        return switch (def.type().getPath()) {
            case "dyson_ring" -> OrbitRole.EQUATORIAL_DYSON;
            case "stellar_forge" -> OrbitRole.POLAR_FORGE;
            case "ringworld" -> OrbitRole.HABITABLE_RING;
            case "mantle_drill" -> OrbitRole.MANTLE_PIERCE;
            case "wormhole_tap" -> OrbitRole.RIFT_SIPHON;
            default -> OrbitRole.LOW_ORBIT;
        };
    }

    public boolean ensureCommissioned(MegastructureDef def, java.util.UUID actorId) {
        if (server == null || state == null || def == null || state.commissioned(def.id())) return false;
        var body = target(def.hostBody());
        if (body == null) return false;
        var project = new CommissionedProject(
                def.id(), def.hostBody(), body.systemId(), body.kind(),
                defaultOrbit(def), def.type(), def.zone().slotIndex(),
                actorId, server.overworld().getGameTime());
        return state.commission(project);
    }

    public boolean commission(ServerPlayer actor, ResourceLocation targetId, OrbitRole orbitRole, ResourceLocation blueprintType) {
        if (server == null || actor.getServer() != server || !server.isSameThread()) return false;
        var body = target(targetId);
        if (body == null || !dev.modmind.unbound_mega_api.definition.BlueprintCompliance.isAllowed(body.kind(),orbitRole,blueprintType)) return false;
        if (!state.discoveredTargets().contains(targetId) && !actor.isCreative() && !actor.hasPermissions(2)) return false;
        var base = bases.stream().filter(def -> def.hostBody().equals(targetId) && def.type().equals(blueprintType)).findFirst().orElse(null);
        if (base != null && state.view(base.id()).currentStage() >= base.stages().size()) {
            ensureCommissioned(base, actor.getUUID());
            broadcast();
            return false;
        }
        var used = new java.util.HashSet<Integer>();
        definitions.forEach(def -> used.add(def.zone().slotIndex()));
        state.projects().forEach(project -> used.add(project.zoneIndex()));
        int slot = base == null ? OrbitalZones.nextSlot(used) : base.zone().slotIndex();
        var id = base == null ? ResourceLocation.parse("unbound_mega:project/"+targetId.getNamespace()+"/"+targetId.getPath()+"/"+blueprintType.getPath()) : base.id();
        var project = new CommissionedProject(id,targetId,body.systemId(),body.kind(),orbitRole,blueprintType,slot,actor.getUUID(),server.overworld().getGameTime());
        var def = Projects.synthesize(bases,project,body);
        if (def == null || !state.commission(project)) return false;
        register(def);
        for (var player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(Component.translatable("mega.unbound_mega.announcement",actor.getDisplayName(),
                    Component.translatable(body.displayNameKey()),Component.translatable(blueprintType.toLanguageKey("blueprint"))));
            player.playNotifySound(net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE,net.minecraft.sounds.SoundSource.MASTER,1f,.82f);
        }
        broadcast();
        return true;
    }

    public void refresh(ServerPlayer player) {
        explore(player, null, null);
    }

    private void explore(ServerPlayer player, Trigger event, ResourceLocation id) {
        if (player == null || player instanceof FakePlayer) return;
        var owner = player.getServer();
        if (owner == null) return;
        if (!owner.isSameThread()) {
            owner.execute(() -> explore(player, event, id));
            return;
        }
        if (owner != server) return;
        if (event == Trigger.REACHED || event == Trigger.DISCOVERED) state.discover(id);
        if (event == Trigger.LANDED || event == null) {
            index(player);
            if (event == Trigger.LANDED) for (var body : port.listAllTargets()) {
                if (body.hostDimension().filter(id::equals).isPresent()) state.discover(body.id());
            }
        }
        for (var def : definitions) {
            if (!state.view(def.id()).unlocked() && ((event != null && UnlockRules.matches(def, event, id))
                    || port.hasPlayerUnlocked(player, def.unlock()))) {
                state.unlock(def.id());
            }
        }
    }

    private void syncChanges(ServerTickEvent.Post event) {
        if (event.getServer() != server) return;
        if (server.getTickCount() % 20 == 0) zones.tick(server);
        sampleDyson();
        state.charge(generation().power());
        if (server.getTickCount() % 5 == 0) server.getPlayerList().getPlayers().forEach(dev.modmind.unbound_mega.core.travel.TravelNetwork::sync);
        boolean activityChanged = forge.active() != forgeWorked;
        if (activityChanged) forge = new StellarForge.Reading(forgeWorked, forge.recipes());
        forgeWorked = false;
        if (activityChanged || state.revision() != sentRevision || !reading.equals(sentReading)) broadcast();
    }

    private void broadcast() {
        published = JournalSnapshots.create(definitions, state, reading, forge);
        sentReading = reading;
        var payload = new JournalPayload(published);
        for (var player : server.getPlayerList().getPlayers()) PacketDistributor.sendToPlayer(player, payload);
        sentRevision = state.revision();
    }
}

