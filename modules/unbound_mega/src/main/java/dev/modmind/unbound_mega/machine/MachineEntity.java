package dev.modmind.unbound_mega.machine;

import dev.modmind.unbound_mega.core.OrbitalRules;

import dev.modmind.unbound_mega.core.realm.OrbitalZoneBuilder;
import dev.modmind.unbound_mega.core.type.StellarForge;
import dev.modmind.unbound_mega.core.travel.LiftRide;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import dev.modmind.unbound_mega.core.state.GlobalMegaState.Link;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;
import static dev.modmind.unbound_mega.core.realm.OrbitalZones.*;
import static dev.modmind.unbound_mega.machine.Machines.Role.*;

public final class MachineEntity extends BlockEntity {
    private final RayOutput rays = new RayOutput(() -> level == null ? 0 : level.getGameTime(), this::rayPower)
            .meter(fe -> { if (level instanceof ServerLevel world) Throughput.add(world,0,fe); });

    private int rayPower() {
        if (!(level instanceof ServerLevel world) || isRemoved() || !world.hasChunkAt(worldPosition)) return 0;
        return ENGINE.generation().power();
    }

    private boolean active;
    private boolean wireless;
    public boolean receivingDysonPower() { return wireless; }
    private double orbitSpeed, orbitRadius;
    private int cabinDirection;
    private long cabinStart;

    public double phase(double ticks) {
        double speed = Math.abs(orbitSpeed) > 1e-4 ? orbitSpeed : (active ? 0.024 : 0.009);
        return (ticks * speed + (worldPosition.asLong() & 255) * 0.13) % (2*Math.PI);
    }
    public double tilt(double phase) {
        // Project the orbital transfer window onto the local sky with smooth elevation tracking.
        double radius = orbitRadius > 1.0 ? Math.min(orbitRadius, 34.0) : 16.0;
        return Math.atan2(radius, 24 + 10 * Math.sin(phase * 1.5));
    }
    public static final int WIRELESS_RANGE = 48;
    private int wirelessMode; // 0 = all FE tech (default), 1 = unbound_mega only, 2 = cable only
    private boolean wirelessBeamsVisible = true;
    private final java.util.Set<Long> blockedLinks = new java.util.HashSet<>();
    private final java.util.List<BlockPos> activeLinks = new java.util.ArrayList<>();
    private java.util.List<BlockPos> clientLinks = java.util.List.of();
    public java.util.List<BlockPos> wirelessLinks() { return clientLinks; }
    public boolean wirelessBeamsVisible() { return wirelessBeamsVisible; }

    private static boolean isMegaEnergyMachine(BlockEntity be) {
        if (be instanceof MachineEntity || be instanceof dev.modmind.unbound_mega.orbit.Station) return true;
        var key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
        return key != null && ("unbound_mega".equals(key.getNamespace()) || "unbound_equipment".equals(key.getNamespace()));
    }

    private static IEnergyStorage findEnergySink(ServerLevel world, BlockPos pos) {
        var direct = world.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, pos, null);
        if (direct != null && direct.canReceive()) return direct;
        for (var side : net.minecraft.core.Direction.values()) {
            var cap = world.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, pos, side);
            if (cap != null && cap.canReceive()) return cap;
        }
        return null;
    }

    private void scanWirelessGrid(ServerLevel world) {
        var discovered = new java.util.ArrayList<BlockPos>();
        if (wirelessMode != 2) {
            int cx0 = worldPosition.getX() >> 4, cz0 = worldPosition.getZ() >> 4;
            double r2 = (double) WIRELESS_RANGE * WIRELESS_RANGE;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    var chunk = world.getChunkSource().getChunkNow(cx0 + dx, cz0 + dz);
                    if (chunk == null) continue;
                    for (var be : chunk.getBlockEntities().values()) {
                        if (be == this || be.isRemoved()) continue;
                        if (be instanceof MachineEntity m && m.role == STELLAR_RAY_RECEIVER) continue;
                        BlockPos bp = be.getBlockPos();
                        if (bp.distSqr(worldPosition) > r2) continue;
                        if (wirelessMode == 1 && !isMegaEnergyMachine(be)) continue;
                        if (blockedLinks.contains(bp.asLong())) continue;
                        if (findEnergySink(world, bp) != null) discovered.add(bp.immutable());
                    }
                }
            }
            discovered.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(worldPosition)));
        }
        boolean changed = !discovered.equals(activeLinks);
        activeLinks.clear();
        activeLinks.addAll(discovered);
        if (changed) {
            clientLinks = java.util.List.copyOf(activeLinks);
            sync();
        }
    }

    public CompoundTag rayGridSnapshot(ServerLevel world) {
        scanWirelessGrid(world);
        var tag = new CompoundTag();
        tag.putInt("power", rayPower());
        tag.putBoolean("active", active);
        tag.putInt("mode", wirelessMode);
        tag.putBoolean("beams", wirelessBeamsVisible);
        tag.putInt("range", WIRELESS_RANGE);
        var nodes = new net.minecraft.nbt.ListTag();
        int cx0 = worldPosition.getX() >> 4, cz0 = worldPosition.getZ() >> 4;
        double r2 = (double) WIRELESS_RANGE * WIRELESS_RANGE;
        var found = new java.util.ArrayList<BlockEntity>();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                var chunk = world.getChunkSource().getChunkNow(cx0 + dx, cz0 + dz);
                if (chunk == null) continue;
                for (var be : chunk.getBlockEntities().values()) {
                    if (be == this || be.isRemoved()) continue;
                    if (be instanceof MachineEntity m && m.role == STELLAR_RAY_RECEIVER) continue;
                    if (be.getBlockPos().distSqr(worldPosition) > r2) continue;
                    if (findEnergySink(world, be.getBlockPos()) != null) found.add(be);
                }
            }
        }
        found.sort(java.util.Comparator.comparingDouble(be -> be.getBlockPos().distSqr(worldPosition)));
        for (var be : found) {
            BlockPos bp = be.getBlockPos();
            var sink = findEnergySink(world, bp);
            if (sink == null) continue;
            boolean mega = isMegaEnergyMachine(be);
            boolean modeAllows = wirelessMode == 0 || (wirelessMode == 1 && mega);
            boolean connected = modeAllows && !blockedLinks.contains(bp.asLong());
            var n = new CompoundTag();
            n.putLong("pos", bp.asLong());
            n.putInt("dx", bp.getX() - worldPosition.getX());
            n.putInt("dy", bp.getY() - worldPosition.getY());
            n.putInt("dz", bp.getZ() - worldPosition.getZ());
            n.putDouble("dist", Math.sqrt(bp.distSqr(worldPosition)));
            n.putString("name", be.getBlockState().getBlock().getName().getString());
            n.putInt("energy", sink.getEnergyStored());
            n.putInt("maxEnergy", Math.max(1, sink.getMaxEnergyStored()));
            n.putBoolean("connected", connected);
            n.putBoolean("blocked", blockedLinks.contains(bp.asLong()));
            n.putBoolean("mega", mega);
            nodes.add(n);
        }
        tag.put("nodes", nodes);
        return tag;
    }

    public void handleRayGridAction(ServerLevel world, int action, long targetPos) {
        if (role != STELLAR_RAY_RECEIVER) return;
        switch (action) {
            case 0 -> { // toggle single machine
                if (wirelessMode == 2) wirelessMode = 0;
                if (blockedLinks.contains(targetPos)) blockedLinks.remove(targetPos);
                else blockedLinks.add(targetPos);
            }
            case 1 -> { // connect all
                if (wirelessMode == 2) wirelessMode = 0;
                blockedLinks.clear();
            }
            case 2 -> { // disconnect all currently in range
                int cx0 = worldPosition.getX() >> 4, cz0 = worldPosition.getZ() >> 4;
                double r2 = (double) WIRELESS_RANGE * WIRELESS_RANGE;
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                    var chunk = world.getChunkSource().getChunkNow(cx0 + dx, cz0 + dz);
                    if (chunk == null) continue;
                    for (var be : chunk.getBlockEntities().values()) {
                        if (be != this && !be.isRemoved() && be.getBlockPos().distSqr(worldPosition) <= r2
                                && findEnergySink(world, be.getBlockPos()) != null) {
                            blockedLinks.add(be.getBlockPos().asLong());
                        }
                    }
                }
            }
            case 3 -> wirelessMode = (wirelessMode + 1) % 3;
            case 4 -> wirelessBeamsVisible = !wirelessBeamsVisible;
            default -> {}
        }
        scanWirelessGrid(world);
        setChanged();
        sync();
    }

    private long lastPulseTick = -100;
    private int clientForgeProgress;
    public float forgeRatio() {
        return Math.clamp((forge != null ? forge.progress() : clientForgeProgress) / 1000.0f, 0f, 1f);
    }
    private final java.util.Map<UUID, LiftRide> riders = new java.util.HashMap<>();
    public boolean active() { return active; }
    public Machines.Role role() { return role; }
    public long lastPulseTick() { return lastPulseTick; }

    private void update(boolean running) {
        if (active == running) return;
        active = running;
        sync();
    }

    private void sync() {
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    void launch(ServerLevel world, MegastructureDef def) {
        orbitSpeed = def.spaceAnchor().orbitSpeed();
        orbitRadius = def.spaceAnchor().orbitRadius();
        double angle = phase(world.getGameTime());
        double tilt = tilt(angle);
        double horizontal = Math.sin(tilt)*1.94;
        double x = worldPosition.getX()+.5+horizontal*Math.cos(angle);
        double y = worldPosition.getY()+1.5+1.94*Math.cos(tilt);
        double z = worldPosition.getZ()+.5+horizontal*Math.sin(angle);
        world.sendParticles(ParticleTypes.ELECTRIC_SPARK,x,y,z,24,.12,.12,.12,.28);
        world.sendParticles(ParticleTypes.END_ROD,x,y,z,9,.11,.11,.11,.12);
        world.playSound(null,worldPosition,dev.modmind.unbound_mega.core.sound.MegaSounds.MASS_LAUNCHER_FIRE.get(),SoundSource.BLOCKS,.85f,.95f+world.random.nextFloat()*.12f);
        pulse();
    }

    void pulse() {
        lastPulseTick = level.getGameTime();
        if (role==ORBITAL_HARVESTER_CORE && level instanceof ServerLevel world) {
            world.sendParticles(ParticleTypes.CLOUD,worldPosition.getX()+.5,worldPosition.getY()+1,worldPosition.getZ()+.5,18,.55,.1,.55,.055);
            world.playSound(null,worldPosition,SoundEvents.PISTON_CONTRACT,SoundSource.BLOCKS,.7f,1.2f);
        }
        sync();
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) {
        var data = new CompoundTag();
        data.putString("channel",channel);
        data.putBoolean("demand",mode==LogisticsMode.DEMAND);
        data.putBoolean("active", active);
        saveDeployment(data);
        data.putBoolean("wireless",wireless);
        data.putInt("direction",cabinDirection);
        var def = role == MASS_LAUNCHER ? project() : null;
        if (def != null) {
            var anchor = def.spaceAnchor();
            data.putDouble("speed",anchor.orbitSpeed());
            data.putDouble("radius",anchor.orbitRadius());
        }
        data.putLong("pulse", lastPulseTick);
        if (forge != null) data.putInt("forgeProg", forge.progress());
        if (role == STELLAR_RAY_RECEIVER) {
            data.putBoolean("beams", wirelessBeamsVisible);
            data.putInt("wMode", wirelessMode);
            long[] encoded = new long[activeLinks.size()];
            for (int i = 0; i < activeLinks.size(); i++) encoded[i] = activeLinks.get(i).asLong();
            data.putLongArray("links", encoded);
        }
        if (target != null) data.putString("target", target.toString());
        return data;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    private static final TicketType<ChunkPos> LIFT = TicketType.create("unbound_mega:lift", java.util.Comparator.comparingLong(ChunkPos::toLong), 60);
    final Machines.Role role;
    final PortBuffers buffers;
    private ResourceLocation target;
    private UUID contributor;
    private String name;
    private int cursor;
    private LogisticsMode mode = LogisticsMode.SUPPLY;
    private String channel = "default";
    public String channel() { return channel; }
    public LogisticsMode mode() { return mode; }
    void telemetry(CompoundTag tag) {
        if (role == PLANETARY_LOGISTICS_PAD) {
            var status = padDiagnostic();
            tag.putString("padDiagnostic",status.key());
            tag.putInt("pairedPads",status.paired());
        }
        if (forge != null) forge.save(tag);
        tag.putBoolean("active",active);
        tag.putBoolean("recentTransfer",lastPulseTick>0 && level.getGameTime()-lastPulseTick<20);
        var def = project();
        if (def == null) return;
        if (role==ORBITAL_DROP_RECEIVER) {
            var orbit=level.getServer().getLevel(DIMENSION);
            var pos=dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def).dropSenderPos(center(def));
            int slots=0;
            boolean online=false;
            if (orbit!=null && pos!=null && orbit.hasChunkAt(pos) && orbit.getBlockEntity(pos) instanceof MachineEntity sender
                    && sender.role==ORBITAL_DROP_SENDER && sender.project()!=null && sender.project().id().equals(def.id())) {
                online=true;
                for (int i=0;i<sender.buffers.getSlots();i++) if (!sender.buffers.getStackInSlot(i).isEmpty()) slots++;
            }
            tag.putBoolean("senderOnline",online);
            tag.putInt("senderCargoSlots",slots);
        }
        tag.putString("bound",def.id().toString());
        tag.putString("host",def.hostBody().toString());
        if (role==ORBITAL_HARVESTER_CORE && level instanceof ServerLevel world)
            tag.putInt("period",20);
        tag.putLong("cost",def.behaviorConfig().energyPerCycle());
        tag.putBoolean("built",ENGINE.state().view(def.id()).currentStage()>=def.stages().size());
    }
    int progress() {
        if (forge!=null) return forge.progress();
        if (role==MASS_LAUNCHER || role==PLANETARY_LOGISTICS_PAD)
            return Math.floorMod(level.getGameTime()+(role==MASS_LAUNCHER?worldPosition.asLong():0L),20);
        return cycle;
    }
    public record PadDiagnostic(String key, int paired) {
        public Component message() { return Component.translatable(key,paired); }
    }

    public PadDiagnostic padDiagnostic() {
        if (role != PLANETARY_LOGISTICS_PAD || !(level instanceof ServerLevel world))
            return new PadDiagnostic("pad.unbound_mega.offline",0);
        int paired = 0;
        boolean available = false, unloaded = false;
        for (var peer : GlobalLogisticsNetwork.get(world).peers(channel)) {
            if (peer.mode()==mode || peer.pos().equals(worldPosition)) continue;
            if (!world.hasChunkAt(peer.pos())) { unloaded = true; continue; }
            if (!(world.getBlockEntity(peer.pos()) instanceof MachineEntity other) || other.role!=role
                    || other.mode==mode || !channel.equals(other.channel)) continue;
            paired++;
            if (!available) available = mode==LogisticsMode.SUPPLY ? acceptsCargo(other) : other.acceptsCargo(this);
        }
        String cause = mode==LogisticsMode.SUPPLY && buffers.power.getEnergyStored()<1000 ? "power"
                : available ? "ready" : unloaded ? "offline" : paired>0 ? "full"
                : mode==LogisticsMode.SUPPLY ? "demand" : "supply";
        return new PadDiagnostic("pad.unbound_mega."+cause,paired);
    }

    private boolean acceptsCargo(MachineEntity destination) {
        boolean empty = true;
        for (int slot=0;slot<buffers.getSlots();slot++) {
            var stack = buffers.inventory.extractItem(slot,64,true);
            if (stack.isEmpty()) continue;
            empty = false;
            if (net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(destination.buffers.inventory,stack,true)
                    .getCount()<stack.getCount()) return true;
        }
        if (empty) for (int slot=0;slot<destination.buffers.getSlots();slot++) {
            var stack = destination.buffers.getStackInSlot(slot);
            if (stack.isEmpty() || stack.getCount()<Math.min(stack.getMaxStackSize(),destination.buffers.getSlotLimit(slot))) return true;
        }
        return false;
    }

    public Component describeStatus() {
        var def = project();
        String link = def == null ? "" : " · "+def.hostBody();
        if (role == PLANETARY_LOGISTICS_PAD && level instanceof ServerLevel world)
            return getBlockState().getBlock().getName().append(" · "+mode+" / "+channel+" · ").append(padDiagnostic().message());
        for (int slot=0; slot<buffers.getSlots(); slot++) {
            var stack = buffers.getStackInSlot(slot);
            if (!stack.isEmpty()) { link += " · "+BuiltInRegistries.ITEM.getKey(stack.getItem()); break; }
        }
        return getBlockState().getBlock().getName().append(active ? " 在线" : " 离线").append(link);
    }
    void configure(LogisticsMode next, String name) {
        if (role != PLANETARY_LOGISTICS_PAD || !(level instanceof ServerLevel world)) return;
        channel = name.isBlank() ? "default" : name.strip();
        mode = next;
        GlobalLogisticsNetwork.get(world).put(new GlobalLogisticsNetwork.Pad(worldPosition,mode,channel));
        setChanged();
        sync();
    }
    private int cycle;
    private final ForgeProcess forge;

    MachineEntity(BlockPos pos, BlockState state) {
        super(Machines.TYPE.get(), pos, state);
        role = ((MachineBlock) state.getBlock()).role;
        buffers = new PortBuffers(this);
        forge = role == STELLAR_FORGE_CORE ? new ForgeProcess() : null;
    }

    IItemHandler items() { return role.elevator() || role == STELLAR_RAY_RECEIVER || role == COMMAND_HOLOTABLE ? null : buffers; }
    IEnergyStorage energy() {
        return switch (role) {
            case STELLAR_RAY_RECEIVER -> rays;
            case STELLAR_FORGE_CORE, SPACE_ELEVATOR_BASE -> buffers.inputOnly;
            case PLANETARY_LOGISTICS_PAD, MASS_LAUNCHER, ORBITAL_HARVESTER_CORE -> buffers.power;
            default -> null;
        };
    }

    MegastructureDef project() {
        if (!(level instanceof ServerLevel) || isRemoved() || ENGINE.state() == null) return null;
        if (role == MASS_LAUNCHER && !ENGINE.state().commissioned(target)) return null;
        if (Anchors.isAnchor(role)) return Anchors.linked(role);
        if (forge != null) return level.dimension() == DIMENSION ? ENGINE.zones().at(worldPosition) : null;
        if (level.dimension() == DIMENSION && (role == SPACE_ELEVATOR_TERMINAL || role == ORBITAL_DROP_SENDER
                || role == ORBITAL_HARVESTER_CORE)) return ENGINE.zones().at(worldPosition);
        if (target != null) for (var def : ENGINE.definitions()) if (def.id().equals(target))
            return (role != SPACE_ELEVATOR_BASE || local(def))
                    && (role != MASS_LAUNCHER || canLaunchTo(def))
                    && (role != ORBITAL_DROP_RECEIVER || OrbitalRules.dropEligible(def.type().getPath())) ? def : null;
        return null;
    }

    /**
     * Enforces realistic orbital launch jurisdiction for Mass Launchers:
     * - Cross-star-system launches are always forbidden.
     * - Planetary megastructures (Hub, Harvester) may ONLY be launched from their host planet
     *   or its immediate planet-moon neighborhood (distance <= 3200 space units, e.g. Earth <-> Moon).
     * - Stellar megastructures (Dyson Shell, Stellar Forge, Ringworld) may be launched from any planet
     *   in the same star system.
     * - Earth-domain megastructures (Mantle Drill, Wormhole Tap) require Overworld/Nether or Overworld/End.
     */
    private boolean canLaunchTo(MegastructureDef def) {
        if (level == null || level.dimension() == DIMENSION) return false;
        String type = def.type().getPath();
        if (type.equals("mantle_drill")) {
            return level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER;
        }
        if (type.equals("wormhole_tap")) {
            return level.dimension() == Level.OVERWORLD || level.dimension() == Level.END
                    || dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl.inDomain(level.dimension(), false);
        }
        var launcherBodyOpt = ENGINE.port().findBodyByDimension(level.dimension());
        if (launcherBodyOpt.isEmpty() && level.dimension() == Level.OVERWORLD) {
            launcherBodyOpt = ENGINE.port().findBody(ResourceLocation.parse("unbound:earth"));
        }
        if (launcherBodyOpt.isEmpty()) return false;
        var launcherBody = launcherBodyOpt.get();
        if (!launcherBody.space().location().equals(def.spaceAnchor().spaceDimension())) return false;
        if (type.equals("dyson_ring") || type.equals("stellar_forge") || type.equals("ringworld")) {
            return true;
        }
        if (launcherBody.id().equals(def.hostBody())) return true;
        var targetBodyOpt = ENGINE.port().findBody(def.hostBody());
        return targetBodyOpt.isPresent()
                && launcherBody.center().distanceTo(targetBodyOpt.get().center()) <= 3200.0;
    }

    private boolean local(MegastructureDef def) {
        if (def.type().getPath().equals("mantle_drill")) return ENGINE.state().view(def.id()).currentStage()>0
                && level.dimension()==net.minecraft.world.level.Level.OVERWORLD;
        if (def.type().getPath().equals("wormhole_tap")) return ENGINE.state().view(def.id()).currentStage()>0
                && (level.dimension()==net.minecraft.world.level.Level.OVERWORLD || level.dimension()==net.minecraft.world.level.Level.END
                || dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl.inDomain(level.dimension(),false));
        if (!OrbitalRules.localStation(level.dimension().location(),def.hostDimension(),ENGINE.state().view(def.id()).currentStage())) return false;
        var body = ENGINE.port().findBodyByDimension(level.dimension());
        return body.isEmpty() || body.equals(ENGINE.port().findBody(def.hostBody()));
    }

    List<ResourceLocation> choices() {
        return ENGINE.definitions().stream().filter(def -> {
            var state = ENGINE.state().view(def.id());
            var type = ENGINE.types.get(def);
            if (type == null || !state.unlocked() || level.dimension() == DIMENSION) return false;
            return switch (role) {
                case MASS_LAUNCHER -> ENGINE.state().commissioned(def.id()) && state.currentStage() < def.stages().size() && canLaunchTo(def);
                case SPACE_ELEVATOR_BASE -> local(def) && type.hasElevator(state.currentStage());
                case ORBITAL_DROP_RECEIVER -> ENGINE.state().commissioned(def.id())
                        && OrbitalRules.dropEligible(def.type().getPath());
                default -> false;
            };
        }).map(MegastructureDef::id).toList();
    }

    void placed(ServerPlayer player) {
        if (role == MANTLE_DRILL_ANCHOR && ENGINE.state() != null) {
            ENGINE.state().registerDrillAnchor(player.serverLevel().dimension(), worldPosition);
        }
        if (role == PLANETARY_LOGISTICS_PAD) { configure(mode,channel); return; }
        var options = choices();
        if (role == MASS_LAUNCHER && ENGINE.state().focusedProject()!=null && options.contains(ENGINE.state().focusedProject())) bind(ENGINE.state().focusedProject(),player);
        else if (options.size() == 1) bind(options.getFirst(), player);
    }

    private void link(boolean active) {
        if (target == null || ENGINE.state() == null || role != SPACE_ELEVATOR_BASE && role != ORBITAL_DROP_RECEIVER) return;
        ENGINE.state().setLinked(target, role == SPACE_ELEVATOR_BASE ? Link.ELEVATOR : Link.RECEIVER,
                GlobalPos.of(level.dimension(), worldPosition), active);
    }

    void bind(ResourceLocation id, ServerPlayer player) {
        if ((role==SPACE_ELEVATOR_BASE || role==ORBITAL_DROP_RECEIVER || role==MASS_LAUNCHER) && !choices().contains(id)) return;
        if (!riders.isEmpty()) return;
        link(false);
        target = id;
        contributor = player.getUUID();
        name = player.getGameProfile().getName();
        link(true);
        sync();
        setChanged();
        if (!id.getPath().startsWith("project/")) player.displayClientMessage(Component.translatable(id.toLanguageKey("mega")), true);
    }

    void destroy(ServerLevel world) {
        if (role == MANTLE_DRILL_ANCHOR && ENGINE.state() != null) {
            ENGINE.state().unregisterDrillAnchor(world.dimension(), worldPosition);
        }
        if (role == PLANETARY_LOGISTICS_PAD) GlobalLogisticsNetwork.get(world).remove(worldPosition);
        for (var id : java.util.List.copyOf(riders.keySet()))
            if (world.getPlayerByUUID(id) instanceof ServerPlayer p) LiftSafety.rescue(p,worldPosition);
        riders.clear();
        link(false);
        for (int slot = 0; slot < buffers.getSlots(); slot++) {
            var stack = buffers.getStackInSlot(slot);
            if (!stack.isEmpty()) Containers.dropItemStack(world, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
        }
    }

    void use(ServerPlayer user) {
        if (LiftSafety.marked(user)) return;
        var def = project();
        if (role == COMMAND_HOLOTABLE) { CosmosNetwork.open(user,worldPosition); return; }
        if (role == STELLAR_RAY_RECEIVER) { CosmosNetwork.openRayGrid(user,worldPosition); return; }



        if (!role.elevator() && role != STELLAR_RAY_RECEIVER) { MachineMenu.open(user,this); return; }
        if (role == SPACE_ELEVATOR_BASE && (def == null || user.isShiftKeyDown())) {
            var options = choices();
            if (options.isEmpty()) {
                user.displayClientMessage(Component.translatable("mega.unbound_mega.no_station"),true);
                return;
            }
            if (options.size() > 1 || user.isShiftKeyDown()) {
                TargetMenu.open(user, this, options);
                return;
            }
            bind(options.getFirst(),user);
            def = project();
        }
        if (def == null || !role.elevator()) return;
        depart(user,def);
    }

    void depart(ServerPlayer user,MegastructureDef def) {
        if (LiftSafety.marked(user)) return;
        var state = ENGINE.state().view(def.id());
        var type = ENGINE.types.get(def);
        if (type == null || !type.hasElevator(state.currentStage())) return;
        double reach = Footprint.radius(role) + 2.5;
        var area = new AABB(worldPosition).inflate(reach, 3.5, reach);
        if (!eligible(user,area)) {
            user.displayClientMessage(Component.translatable("lift.unbound_mega.near"),true);
            return;
        }
        if (role == SPACE_ELEVATOR_BASE && !OrbitalRules.canLaunch(user.isCreative(),buffers.power.getEnergyStored())) {
            user.displayClientMessage(Component.translatable("lift.unbound_mega.power",buffers.power.getEnergyStored())
                    .withStyle(net.minecraft.ChatFormatting.RED),true);
            return;
        }
        var base = role == SPACE_ELEVATOR_BASE ? this : returnBase(user,def);
        if (role == SPACE_ELEVATOR_TERMINAL && base == null) {
            user.displayClientMessage(Component.literal("该巨构所在星球尚未建造并绑定地表太空电梯底座，请先乘飞船降落并建造底座！")
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        if (role == SPACE_ELEVATOR_BASE && (!riders.isEmpty() || !hallReady(def))) {
            user.displayClientMessage(Component.translatable("menu.unbound_mega.offline"),true);
            return;
        }
        if (role == SPACE_ELEVATOR_BASE && !clear(0,LiftRide.RISE)) {
            user.displayClientMessage(Component.translatable("lift.unbound_mega.blocked"),true);
            return;
        }
        var group = new java.util.ArrayList<>(user.serverLevel().getEntitiesOfClass(ServerPlayer.class,area,p -> eligible(p,area)));
        group.remove(user);
        group.addFirst(user);
        if (riders.isEmpty()) begin(group,base,def);
    }

    private static boolean eligible(ServerPlayer p,AABB area) {
        return p.isAlive() && !p.isSpectator() && !p.isPassenger() && !p.isShiftKeyDown()
                && !LiftSafety.marked(p) && area.intersects(p.getBoundingBox());
    }

    private MachineEntity returnBase(ServerPlayer user,MegastructureDef def) {
        String preferred = user.getPersistentData().getString("unbound_mega:return/"+def.id());
        var links = ENGINE.state().view(def.id()).linkedElevators();
        for (var link : links.stream().sorted(java.util.Comparator.comparing(pos -> !preferred.equals(pos.toString()))).toList()) {
            var ground = user.server.getLevel(link.dimension());
            if (ground != null && ground.getBlockEntity(link.pos()) instanceof MachineEntity base
                    && base.role == SPACE_ELEVATOR_BASE && base.local(def) && def.id().equals(base.target) && base.riders.isEmpty()) return base;
        }
        return null;
    }

    static BlockPos safeOutside(ServerLevel world, BlockPos base, Machines.Role role) {
        for (int y : new int[]{1,0}) for (var dir : new net.minecraft.core.Direction[]{
                net.minecraft.core.Direction.SOUTH,net.minecraft.core.Direction.NORTH,
                net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.WEST}) {
            var feet = base.relative(dir, Footprint.radius(role) + 1).above(y);
            if (TravelNetwork.safe(world,feet) && world.getBlockState(feet.below()).isFaceSturdy(
                    world,feet.below(),net.minecraft.core.Direction.UP)) return feet;
        }
        return base.above(Footprint.height(role));
    }

    private boolean matchesHostPlanet(ServerLevel ground, MegastructureDef def) {
        if (ground == null || ground.dimension() == DIMENSION) return false;
        String type = def.type().getPath();
        if (type.equals("mantle_drill")) return ground.dimension() == Level.OVERWORLD;
        if (type.equals("wormhole_tap")) {
            return ground.dimension() == Level.OVERWORLD || ground.dimension() == Level.END
                    || dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl.inDomain(ground.dimension(), false);
        }
        if (ground.dimension().location().equals(def.hostDimension())) return true;
        var body = ENGINE.port().findBodyByDimension(ground.dimension());
        return body.isPresent() && body.get().id().equals(def.hostBody());
    }

    private void land(ServerPlayer p,MegastructureDef def) {
        var saved=p.getPersistentData().getCompound("unbound_mega:departure/"+def.id());
        var key=ResourceLocation.tryParse(saved.getString("dimension"));
        for (var pos : new GlobalPos[]{destination,key==null ? null : GlobalPos.of(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,key),
                BlockPos.of(saved.getLong("pos")))}) {
            if (pos==null || pos.dimension()==DIMENSION) continue;
            var ground=p.server.getLevel(pos.dimension());
            if (!matchesHostPlanet(ground, def)) continue;
            var feet=safeOutside(ground,pos.pos(),SPACE_ELEVATOR_BASE);
            if (TravelNetwork.safe(ground,feet)) { OrbitalZoneBuilder.move(p,ground,feet); return; }
        }
        // Never teleport a player from another planet's orbital station back to Overworld spawn!
        // Safely return them to this station's terminal deck instead.
        var orbit = p.server.getLevel(DIMENSION);
        if (orbit != null) {
            var layout = dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def);
            OrbitalZoneBuilder.move(p, orbit, layout.arrivalPos(center(def)), layout.arrivalYaw(), 5);
            p.displayClientMessage(Component.literal("目标星球地表太空电梯底座已失效，已安全返回轨道空间站！")
                    .withStyle(net.minecraft.ChatFormatting.GOLD), true);
        } else {
            LiftSafety.spawn(p);
        }
    }

    private boolean hallReady(MegastructureDef def) {
        var orbit = level.getServer().getLevel(DIMENSION);
        if (orbit == null) return false;
        var layout = dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def);
        var termPos = layout.elevatorTerminalPos(center(def));
        var arrPos = layout.arrivalPos(center(def));
        if (termPos == null) return false;
        orbit.getChunkAt(termPos);
        orbit.getChunkAt(arrPos);
        return orbit.getBlockEntity(termPos) instanceof MachineEntity station
                && station.role == SPACE_ELEVATOR_TERMINAL && TravelNetwork.safe(orbit, arrPos);
    }

    private boolean clear(double a,double b) {
        var feet = worldPosition.above(Footprint.height(role));
        if (ElevatorCabinEntity.rift(level)) {
            double scale=(62.0-Footprint.height(role))/LiftRide.RISE;
            a*=scale;
            b*=scale;
        }
        return level.noCollision(new AABB(feet.getX()-.52,feet.getY()+Math.min(a,b),feet.getZ()-.52,
                feet.getX()+1.52,feet.getY()+Math.max(a,b)+2,feet.getZ()+1.52));
    }

    private ElevatorCabinEntity cabin;
    private GlobalPos destination;
    public boolean traveling() { return cabinDirection!=0; }

    private void begin(List<ServerPlayer> group,MachineEntity base,MegastructureDef def) {
        boolean up=base==this;
        destination=base==null ? null : GlobalPos.of(base.level.dimension(),base.worldPosition);
        var ground = (ServerLevel)level;
        cabin=new ElevatorCabinEntity(Machines.CABIN.get(),ground);
        cabin.depart(worldPosition,up);
        if (!ground.addFreshEntity(cabin)) return;
        cabinDirection = up ? 1 : -1;
        cabinStart = level.getGameTime();
        var chunk = new ChunkPos(worldPosition);
        ground.getChunkSource().addRegionTicket(LIFT,chunk,3,chunk);
        for (var p : group) {
            if (riders.size()>=9 || !p.startRiding(cabin,true)) continue;
            riders.put(p.getUUID(),new LiftRide());
            LiftSafety.mark(p,worldPosition);
            p.fallDistance=0;
            var groundId=base==null?ResourceLocation.tryParse(p.getPersistentData()
                    .getCompound("unbound_mega:departure/"+def.id()).getString("dimension")):base.level.dimension().location();
            TravelNetwork.lift(p,cabinDirection,def.id(),groundId==null?Level.OVERWORLD.location():groundId);
            p.playNotifySound(SoundEvents.PISTON_EXTEND,SoundSource.BLOCKS,.8f,.65f);
        }
        if (riders.isEmpty()) {
            cabinDirection=0;
            cabin.discard();
        } else if (up && !group.getFirst().isCreative()) buffers.pay(OrbitalRules.ASCENT_COST);
        sync();
    }

    boolean carrying(ServerPlayer p) { return riders.containsKey(p.getUUID()); }
    void disembark(ServerPlayer p) {
        riders.remove(p.getUUID());
        if (p.getVehicle()==cabin) p.stopRiding();
        if (riders.isEmpty()) { cabinDirection = 0; sync(); }
    }

    private void animate(ServerLevel world) {
        var def = project();
        var type = def == null ? null : ENGINE.types.get(def);
        boolean valid = type != null && type.hasElevator(ENGINE.state().view(def.id()).currentStage());
        boolean up = cabinDirection == 1;
        var chunk = new ChunkPos(worldPosition);
        world.getChunkSource().addRegionTicket(LIFT,chunk,3,chunk);
        for (var id : java.util.List.copyOf(riders.keySet())) {
            if (!(world.getPlayerByUUID(id) instanceof ServerPlayer p)) {
                riders.remove(id);
                continue;
            }
            var ride = riders.get(id);
            double previous = LiftRide.height(LiftRide.DURATION-ride.remaining(),up);
            double next = LiftRide.height(LiftRide.DURATION-ride.remaining()+1,up);

            var status = ride.step(valid && p.isAlive() && !p.isShiftKeyDown() && p.getVehicle()==cabin
                    && LiftSafety.marked(p) && (!up || clear(previous,next)));
            if (status == LiftRide.State.CANCELLED || status == LiftRide.State.ARRIVED && up && !hallReady(def)) {
                p.stopRiding();
                LiftSafety.rescue(p,worldPosition);
                p.displayClientMessage(Component.translatable("lift.unbound_mega.cancel"),true);
            } else {
                p.fallDistance=0;
                int left = ride.remaining();
                if (left%24 == 0) p.playNotifySound(dev.modmind.unbound_mega.core.sound.MegaSounds.ELEVATOR_HUM.get(),SoundSource.BLOCKS,.55f,
                        .6f+(float)next/LiftRide.RISE);
                if (status == LiftRide.State.MOVING) {
                    if (left%5 == 0) p.displayClientMessage(Component.translatable(up?"lift.unbound_mega.up":"lift.unbound_mega.down",
                            String.format(java.util.Locale.ROOT,"%.1f",left/20.0)),true);
                    continue;
                }
                p.stopRiding();
                LiftSafety.finish(p);
                if (!up) {
                    land(p,def);
                }
                else {
                    var departure = new CompoundTag();
                    departure.putString("dimension",world.dimension().location().toString());
                    departure.putLong("pos",worldPosition.asLong());
                    p.getPersistentData().put("unbound_mega:departure/"+def.id(),departure);
                    p.getPersistentData().putString("unbound_mega:return/"+def.id(),GlobalPos.of(world.dimension(),worldPosition).toString());
                    var layout = dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def);
                    OrbitalZoneBuilder.move(p, world.getServer().getLevel(DIMENSION), layout.arrivalPos(center(def)), layout.arrivalYaw(), 5);
                }
                TravelNetwork.lift(p,up?2:-2,def.id(),(up?world:p.serverLevel()).dimension().location());
                p.playNotifySound(SoundEvents.PISTON_CONTRACT,SoundSource.BLOCKS,.8f,.85f);
            }
            riders.remove(id);
        }
        if (riders.isEmpty()) { cabinDirection = 0; sync(); }
    }

    private boolean built;
    private long deployTick;
    public boolean built() { return built; }
    public long deployTick() { return deployTick; }
    private boolean formed;
    BlockPos outside(net.minecraft.core.Direction side) {
        int h = Footprint.height(role);
        return worldPosition.relative(side, side == net.minecraft.core.Direction.UP ? h
                : side == net.minecraft.core.Direction.DOWN || h == 1 ? 1 : Footprint.radius(role)+1);
    }

    void tick(ServerLevel world) {
        if (!formed) {
            if (!MachineBlock.fill(world,worldPosition,role)) return;
            formed = true;
        }
        if (role==COMMAND_HOLOTABLE) return;
        if (role==ORBITAL_HARVESTER_CORE || role==STELLAR_FORGE_CORE) {
            var station = world.dimension()==DIMENSION ? project() : null;
            boolean built = station!=null && ENGINE.state().view(station.id()).currentStage()>0;
            int received = OrbitalRules.deliver(built,ENGINE.generation(),buffers.inputOnly);
            Throughput.add(world,0,received);
            boolean receiving = received>0;
            if (wireless!=receiving) {
                wireless=receiving;
                sync();
            }
        }
        if (role==PLANETARY_LOGISTICS_PAD) {
            if (world.getGameTime()%20==0) {
                var network = GlobalLogisticsNetwork.get(world);
                network.put(new GlobalLogisticsNetwork.Pad(worldPosition,mode,channel));
                cursor = network.send(world,this,cursor);
                update(world.getGameTime()-lastPulseTick < 20);
            }
            return;
        }
        if (Anchors.isAnchor(role)) {
            var def = project();
            boolean complete = def!=null && ENGINE.state().view(def.id()).currentStage()>=def.stages().size();
            if (complete!=built) {
                built=complete;
                deployTick=world.getGameTime();
                setChanged();
                sync();
            }
            if (built && world.getGameTime()-deployTick==35) {
                world.playSound(null,worldPosition,SoundEvents.GENERIC_EXPLODE.value(),SoundSource.BLOCKS,2,.65f);
                world.sendParticles(ParticleTypes.ELECTRIC_SPARK,worldPosition.getX()+.5,worldPosition.getY()+3,
                        worldPosition.getZ()+.5,95,1.6,.45,1.6,.34);
            }
            if (world.getGameTime()%10==0 && Anchors.allowed(world,role)) {
                Anchors.lock(this,built ? def : null);
                boolean moved=built && Anchors.pull(world,this);
                update(built && (moved || world.getGameTime()-lastPulseTick<22));
                if (active && role==RIFT_TAP_ANCHOR)
                    world.sendParticles(ParticleTypes.PORTAL,worldPosition.getX()+.5,worldPosition.getY()+3,worldPosition.getZ()+.5,32,1,.6,1,.32);
                if (active && role==MANTLE_DRILL_ANCHOR) {
                    world.sendParticles(ParticleTypes.LAVA,worldPosition.getX()+.5,worldPosition.getY()+3,worldPosition.getZ()+.5,8,1,.2,1,.1);
                    world.sendParticles(ParticleTypes.CLOUD,worldPosition.getX()+.5,worldPosition.getY()+3,worldPosition.getZ()+.5,12,1,.2,1,.08);
                }
            }
            return;
        }
        if (forge != null) {
            long burstAge = world.getGameTime() - lastPulseTick;
            double cx = worldPosition.getX() + 0.5, cy = worldPosition.getY() + 2.25, cz = worldPosition.getZ() + 0.5;
            if (burstAge == 1) {
                // Phase A: Star-core implosion charge right before Thor Star-Hammer drop!
                world.playSound(null, worldPosition, dev.modmind.unbound_mega.core.sound.MegaSounds.STELLAR_FORGE_HUM.get(), SoundSource.BLOCKS, 1.8f, 1.55f);
                world.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 48, 2.2, 1.8, 2.2, 0.08);
            } else if (burstAge == 12) {
                // Phase B: NIDAVELLIR STAR-HAMMER IMPACT! Multi-layered thunder + plasma blast + heavy anvil strike!
                world.playSound(null, worldPosition, dev.modmind.unbound_mega.core.sound.MegaSounds.MASS_LAUNCHER_FIRE.get(), SoundSource.BLOCKS, 2.4f, 0.52f);
                world.playSound(null, worldPosition, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 2.0f, 0.72f);
                world.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2.2f, 0.45f);
                world.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.6f, 0.85f);
                world.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 120, 1.2, 0.8, 1.2, 0.48);
                world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 60, 1.0, 1.2, 1.0, 0.36);
                world.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 90, 1.4, 2.4, 1.4, 0.34);
                world.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, 110, 2.0, 1.6, 2.0, 0.55);
                for (var nearby : world.getEntitiesOfClass(ServerPlayer.class, new AABB(worldPosition).inflate(48))) {
                    nearby.displayClientMessage(Component.literal("[ 恒星奇点锻造完成 · 群星重锤落锻 ]")
                            .withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD), true);
                }
            } else if (burstAge == 26) {
                // Phase C: Secondary harmonic shockwave chime
                world.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 1.4f, 0.65f);
                world.sendParticles(ParticleTypes.END_ROD, cx, cy + 1.0, cz, 40, 3.6, 0.6, 3.6, 0.14);
            }
            var def = project();
            int stage = def != null && StellarForge.ID.equals(def.type())
                    && ENGINE.types.get(def) instanceof StellarForge
                    ? ENGINE.state().view(def.id()).currentStage() : 0;
            int prevProg = forge.progress();
            boolean working = buffers.power.getEnergyStored() > 0 && forge.tick(stage, buffers);
            update(working);
            if (active) {
                ENGINE.reportForgeWork();
                int nowProg = forge.progress();
                if (Math.abs(nowProg - prevProg) >= 20 || world.getGameTime() % 10 == 0) sync();
                float ratio = nowProg / 1000.0f;
                // Swirling Nidavellir solar-forge plasma vortex particles while forging!
                if (world.getGameTime() % 2 == 0) {
                    double ang = world.getGameTime() * (0.28 + ratio * 0.45);
                    double rad = 2.6 - ratio * 1.4;
                    world.sendParticles(ParticleTypes.FLAME, cx + Math.cos(ang) * rad, cy + 0.3 * Math.sin(ang * 2), cz + Math.sin(ang) * rad, 3, 0.12, 0.12, 0.12, 0.04);
                    world.sendParticles(ParticleTypes.END_ROD, cx - Math.cos(ang) * rad, cy + 4.5 - (world.getGameTime() % 16) * 0.25, cz - Math.sin(ang) * rad, 2, 0.08, 0.08, 0.08, 0.02);
                    if (ratio >= 0.70f) {
                        world.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, 8, 1.2, 1.2, 1.2, 0.22);
                    }
                }
                if (world.getGameTime() % 18 == 0) {
                    world.playSound(null, worldPosition, dev.modmind.unbound_mega.core.sound.MegaSounds.STELLAR_FORGE_HUM.get(),
                            SoundSource.BLOCKS, 0.65f + ratio * 0.65f, 0.68f + ratio * 0.72f);
                }
            }
            return;
        }
        if (role == STELLAR_RAY_RECEIVER) {
            update(rayPower() > 0);
            if ((world.getGameTime() + worldPosition.asLong()) % 20 == 0) {
                scanWirelessGrid(world);
            }
            if (active) {
                rays.push(side -> {
                    var neighbor = outside(side);
                    return world.hasChunkAt(neighbor) ? world.getCapability(
                            net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                            neighbor, side.getOpposite()) : null;
                });
                if (wirelessMode != 2 && !activeLinks.isEmpty()) {
                    for (var bp : activeLinks) {
                        int budget = rays.getEnergyStored();
                        if (budget <= 0) break;
                        if (!world.hasChunkAt(bp)) continue;
                        var sink = findEnergySink(world, bp);
                        if (sink == null) continue;
                        int want = Math.min(budget, Math.max(200000, sink.getMaxEnergyStored()));
                        int accepted = sink.receiveEnergy(want, false);
                        if (accepted > 0) rays.extractEnergy(accepted, false);
                    }
                }
            }
            return;
        }
        if (!riders.isEmpty() && world.getGameTime() > cabinStart) animate(world);
        if (role == SPACE_ELEVATOR_BASE && world.getGameTime() % 10 == 0) {
            var bound = project();
            update(bound != null && ENGINE.types.get(bound) != null
                    && ENGINE.types.get(bound).hasElevator(ENGINE.state().view(bound.id()).currentStage()));
        }
        if (role == ORBITAL_DROP_RECEIVER && world.getGameTime() - lastPulseTick == 16) {
            world.playSound(null,worldPosition,dev.modmind.unbound_mega.core.sound.MegaSounds.DROP_DISPATCH.get(),SoundSource.BLOCKS,.9f,.95f);
            world.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, worldPosition.getX() + .5, worldPosition.getY() + 1.1,
                    worldPosition.getZ() + .5, 9, .4, .1, .4, .02);
            world.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + .5, worldPosition.getY() + 1.1,
                    worldPosition.getZ() + .5, 28, .3, .1, .3, .19);
        }
        if ((role == ORBITAL_DROP_RECEIVER || role == ORBITAL_HARVESTER_CORE)
                && (world.getGameTime() + worldPosition.asLong()) % 10 == 0) Logistics.eject(world, this);
        if (role.elevator() || role == ORBITAL_DROP_RECEIVER) return;
        if (role != ORBITAL_HARVESTER_CORE && (world.getGameTime() + worldPosition.asLong()) % 20 != 0) return;
        var def = project();
        if (def == null) {
            update(false);
            return;
        }
        switch (role) {
            case MASS_LAUNCHER -> Logistics.launch(world, this, def, contributor, name);
            case ORBITAL_DROP_SENDER -> {
                update(!ENGINE.state().view(def.id()).linkedReceivers().isEmpty());
                var expectedSender = dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def).dropSenderPos(dev.modmind.unbound_mega.core.realm.OrbitalZones.center(def));
                if (worldPosition.equals(expectedSender)
                        && !(ENGINE.types.get(def) instanceof dev.modmind.unbound_mega.core.type.OrbitalHarvester))
                    Logistics.harvest(world, this, def, world.random);
                int next = Logistics.send(world, this, def, cursor);
                if (next != cursor) {
                    cursor = next;
                    setChanged();
                }
            }
            case ORBITAL_HARVESTER_CORE -> {
                int period = 20;
                update(period > 0 && ENGINE.state().view(def.id()).currentStage() >= def.stages().size()
                        && buffers.power.getEnergyStored() >= def.behaviorConfig().energyPerCycle());
                if (!active) return;
                if (++cycle == 10 && Anchors.locked(world,def)) Logistics.mine(world,this,def,world.random);
                if (cycle >= period) {
                    cycle = 0;
                    Logistics.harvest(world, this, def, world.random);
                }
                if (cycle % 20 == 0) setChanged();
            }
            default -> {}
        }
    }

    private void saveDeployment(CompoundTag tag) {
        if (!Anchors.isAnchor(role)) return;
        tag.putBoolean("built",built);
        tag.putLong("deployTick",deployTick);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        saveDeployment(tag);
        tag.putString("channel",channel);
        tag.putBoolean("demand",mode == LogisticsMode.DEMAND);
        buffers.save(tag, lookup);
        if (forge != null) forge.save(tag);
        if (target != null) tag.putString("target", target.toString());
        if (contributor != null) {
            tag.putUUID("contributor", contributor);
            tag.putString("name", name);
        }
        tag.putInt("cursor", cursor);
        tag.putInt("cycle", cycle);
        if (role == STELLAR_RAY_RECEIVER) {
            tag.putInt("wMode", wirelessMode);
            tag.putBoolean("beams", wirelessBeamsVisible);
            tag.putLongArray("blockedLinks", blockedLinks.stream().mapToLong(Long::longValue).toArray());
        }
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        built=tag.getBoolean("built");
        deployTick=tag.getLong("deployTick");
        mode = tag.getBoolean("demand") ? LogisticsMode.DEMAND : LogisticsMode.SUPPLY;
        channel = tag.contains("channel") ? tag.getString("channel") : "default";
        if (tag.contains("pulse")) {
            active = tag.getBoolean("active");
            wireless = tag.getBoolean("wireless");
            orbitSpeed = tag.getDouble("speed");
            orbitRadius = tag.getDouble("radius");
            cabinDirection = tag.getInt("direction");
            lastPulseTick = tag.getLong("pulse");
            if (tag.contains("forgeProg")) clientForgeProgress = tag.getInt("forgeProg");
            target = ResourceLocation.tryParse(tag.getString("target"));
            if (tag.contains("beams")) wirelessBeamsVisible = tag.getBoolean("beams");
            if (tag.contains("wMode")) wirelessMode = tag.getInt("wMode");
            if (tag.contains("links")) {
                long[] raw = tag.getLongArray("links");
                var list = new java.util.ArrayList<BlockPos>(raw.length);
                for (long packed : raw) list.add(BlockPos.of(packed));
                clientLinks = list;
            }
            return;
        }
        buffers.load(tag, lookup);
        if (forge != null) forge.load(tag);
        target = tag.contains("target") ? ResourceLocation.tryParse(tag.getString("target")) : null;
        contributor = tag.hasUUID("contributor") ? tag.getUUID("contributor") : null;
        name = tag.getString("name");
        cursor = tag.getInt("cursor");
        cycle = tag.getInt("cycle");
        if (tag.contains("wMode")) wirelessMode = Math.clamp(tag.getInt("wMode"), 0, 2);
        if (tag.contains("beams")) wirelessBeamsVisible = tag.getBoolean("beams");
        blockedLinks.clear();
        for (long packed : tag.getLongArray("blockedLinks")) blockedLinks.add(packed);
    }

    long deficit(ItemStack stack) {
        var def = project();
        if (def == null || contributor == null) return 0;
        var state = ENGINE.state().view(def.id());
        if (!state.unlocked() || state.currentStage() >= def.stages().size()) return 0;
        var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (var req : def.stages().get(state.currentStage()).requirements()) {
            if (req.item().equals(item)) return Math.max(0, req.count() - state.deliveredMaterials().getOrDefault(item, 0L));
        }
        return 0;
    }
}
