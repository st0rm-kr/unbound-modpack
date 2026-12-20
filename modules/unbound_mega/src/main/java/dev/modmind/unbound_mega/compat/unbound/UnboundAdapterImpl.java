package dev.modmind.unbound_mega.compat.unbound;

import dev.modmind.unbound_mega.core.MegaServer;
import dev.modmind.unbound_mega.core.travel.*;
import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;
import dev.modmind.unbound_mega_api.compat.*;
import java.util.List;
import dev.modmind.unbound_mega_api.compat.*;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import me.moltea.unbound.api.journal.Journal;
import me.moltea.unbound.api.journal.JournalEvents;
import me.moltea.unbound.api.journal.JournalState;
import me.moltea.unbound.api.life.Environment;
import me.moltea.unbound.api.sky.Sky;
import me.moltea.unbound.api.sky.SkyEvents;
import me.moltea.unbound.api.space.Ships;
import me.moltea.unbound.api.space.Space;
import me.moltea.unbound.api.space.SpaceBody;
import me.moltea.unbound.api.space.SpaceEvents;
import me.moltea.unbound.api.travel.Destination;
import me.moltea.unbound.api.travel.Travel;
import me.moltea.unbound.api.travel.TravelEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

public final class UnboundAdapterImpl implements UnboundPort {
    public static void bootstrap(MegaServer engine) {
        observeJournal(engine::refresh);
        SkyEvents.CONSTELLATION_COMPLETED.register((player, id, telescope) -> engine.constellationCompleted(player, id));
        engine.install();
    }

    private static Optional<Destination> destination(SpaceBody body) {
        return Optional.ofNullable(body.destination()).map(Travel::destination);
    }

    private static CelestialBodyInfo describe(SpaceBody body) {
        return new CelestialBodyInfo(body.id(), body.space(), destination(body).map(Destination::dimension),
                body.center(), body.radius());
    }

    @Override
    public Optional<CelestialBodyInfo> findBody(ResourceLocation bodyId) {
        return Optional.ofNullable(Space.body(bodyId)).map(UnboundAdapterImpl::describe);
    }

    @Override
    public Optional<CelestialBodyInfo> findBodyByDimension(ResourceKey<Level> dimension) {
        Destination target = Travel.destinationOf(dimension);
        if (target == null) return Optional.empty();
        return Space.spaces().stream().flatMap(space -> Space.bodies(space).stream())
                .filter(body -> target.id().equals(body.destination())).findFirst().map(UnboundAdapterImpl::describe);
    }

    @Override
    public List<CelestialBodyInfo> allBodies() {
        return Space.spaces().stream().flatMap(space -> Space.bodies(space).stream())
                .map(UnboundAdapterImpl::describe).toList();
    }

    @Override
    public boolean isSpaceDimension(ResourceKey<Level> dimension) {
        return Space.isSpace(dimension);
    }

    private static boolean has(ServerPlayer player, String key) {
        return key != null && !key.isBlank() && Journal.has(player, key);
    }

    static List<String> journalKeys(ResourceLocation target) {
        return target.getNamespace().equals("unbound")
                ? List.of(target.getPath(), target.toString()) : List.of(target.toString());
    }

    @Override
    public boolean hasPlayerUnlocked(ServerPlayer player, UnlockCondition condition) {
        if (!"server_any_player".equals(condition.mode())) return false;
        ResourceLocation target = condition.target();
        switch (condition.condition()) {
            case "in_dimension": return player.level().dimension().location().equals(target);
            case "journal_key": return journalKeys(target).stream().anyMatch(key -> has(player, key));
            case "journal_node": return journalKeys(target).stream().anyMatch(key -> Journal.state(player, key) == JournalState.DONE);
            case "constellation_completed": return Sky.hasCompleted(player, target);
        }
        SpaceBody body = Space.body(target);
        Destination dest = body == null ? Travel.destination(target) : destination(body).orElse(null);
        if (dest == null && body == null) {
            dest = Travel.destinations().stream().filter(d -> d.dimension().location().equals(target)).findFirst().orElse(null);
        }
        boolean landed = dest != null && has(player, dest.landingKey());
        return switch (condition.condition()) {
            case "landed" -> landed;
            case "reached" -> body != null && has(player, body.reachedKey());
            case "reached_or_landed" -> landed || (body != null && has(player, body.reachedKey()));
            case "discovered", "landed_or_discovered" ->
                    (landed && condition.condition().equals("landed_or_discovered"))
                    || Sky.hasDiscovered(player, target)
                    || (body != null && (Space.discovered(player, body) || has(player, body.discoveryKey())))
                    || (dest != null && has(player, dest.discovery()));
            default -> false;
        };
    }

    @Override
    public void onAnyPlayerBodyReached(BiConsumer<ServerPlayer, ResourceLocation> listener) {
        SpaceEvents.BODY_REACHED.register((player, ship, body) -> listener.accept(player, body.id()));
    }

    @Override
    public void onAnyPlayerLanded(BiConsumer<ServerPlayer, ResourceKey<Level>> listener) {
        TravelEvents.LANDING.register((player, destination, pos, first) -> listener.accept(player, destination.dimension()));
    }


    private static final ResourceLocation DEPTHS = ResourceLocation.parse("unbound_mega:nether_depths");
    private static final ResourceLocation RIFT = ResourceLocation.parse("unbound_mega:end_rift");

    @Override public List<StarSystemInfo> listStarSystems() {
        var systems = new java.util.ArrayList<StarSystemInfo>();
        for (var space : Space.spaces()) systems.add(new StarSystemInfo(space.location(),
                space.location().toLanguageKey("dimension"), TargetKind.STAR, systems.size()));
        for (var domain : domains()) systems.add(new StarSystemInfo(domain.systemId(),
                domain.systemId().toLanguageKey("dimension"), domain.kind(), systems.size()));
        return List.copyOf(systems);
    }

    private static List<CelestialTarget> domains() {
        return List.of(new CelestialTarget(DEPTHS, ResourceLocation.parse("unbound_mega:depths_domain"),
                TargetKind.VENT_DOMAIN, DEPTHS.toLanguageKey("body"), Optional.of(Level.OVERWORLD.location()), "nether", 18, .4f, false),
                new CelestialTarget(RIFT, ResourceLocation.parse("unbound_mega:rift_domain"),
                TargetKind.RIFT_DOMAIN, RIFT.toLanguageKey("body"), Optional.of(Level.END.location()), "end", 18, .25f, false));
    }

    @Override public List<CelestialTarget> listAllTargets() {
        var targets = new java.util.ArrayList<CelestialTarget>();
        for (var space : Space.spaces()) for (var body : Space.bodies(space)) {
            if (destination(body).map(Destination::dimension)
                    .filter(dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION::equals).isPresent()) {
                continue;
            }
            var id = body.id();
            var kind = switch (body.kind().name()) {
                case "STAR" -> TargetKind.STAR;
                case "MOON" -> TargetKind.MOON;
                case "GAS_GIANT" -> TargetKind.GAS_GIANT;
                default -> switch (id.toString()) {
                    case "unbound:jupiter", "unbound:saturn", "unbound:uranus", "unbound:neptune" -> TargetKind.GAS_GIANT;
                    default -> space.location().toString().equals("unbound:solar_system") ? TargetKind.PLANET : TargetKind.EXOPLANET;
                };
            };
            String key = body.name().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents name
                    ? name.getKey() : body.name().getString();
            targets.add(new CelestialTarget(id, space.location(), kind, key,
                    destination(body).map(dest -> dest.dimension().location()), id.getNamespace()+":textures/gui/sprites/observatory/body/"+id.getPath()+".png",
                    Math.max(18, body.radius()+8), .36f, id.toString().equals("unbound:earth")));
        }
        targets.addAll(domains());
        return List.copyOf(targets);
    }

    public static Optional<ResourceLocation> location(ServerPlayer player) {
        var dim=player.level().dimension();
        if (Space.isSpace(dim)) return Optional.ofNullable(Space.nearest(dim,player.position())).map(SpaceBody::id);
        if (dim==Level.OVERWORLD) return Optional.of(ResourceLocation.parse("unbound:earth"));
        if (dim==Level.NETHER || inDomain(dim,true)) return Optional.of(DEPTHS);
        if (dim==Level.END || inDomain(dim,false)) return Optional.of(RIFT);
        return dev.modmind.unbound_mega.ModMindEntry.ENGINE.port().listAllTargets().stream()
                .filter(b->b.hostDimension().filter(dim.location()::equals).isPresent()).map(b->b.id()).findFirst();
    }

    public static boolean inDomain(ResourceKey<Level> dimension, boolean vent) {
        for (var key : vent ? Sky.vents() : Sky.rifts()) {
            var dest = vent ? Sky.belowVent(key) : Sky.beyondRift(key);
            if (dest != null && dimension.equals(dest.dimension())) return true;
        }
        return false;
    }

    @Override public boolean isTargetDiscovered(ServerPlayer player, ResourceLocation id) {
        if (id.toString().equals("unbound:earth")) return true;
        var here = player.level().dimension();
        if (id.equals(DEPTHS) || id.equals(RIFT)) {
            boolean vent = id.equals(DEPTHS);
            if (here == (vent ? Level.NETHER : Level.END)) return true;
            for (var key : vent ? Sky.vents() : Sky.rifts()) {
                if (vent ? Sky.hasFoundVent(player, key) : Sky.hasFoundRift(player, key)) return true;
                var dest = vent ? Sky.belowVent(key) : Sky.beyondRift(key);
                if (dest != null && (here.equals(dest.dimension()) || has(player, dest.landingKey()))) return true;
            }
            return false;
        }
        var body = Space.body(id);
        return body != null && (Sky.hasDiscovered(player,id) || Space.discovered(player,body)
                || has(player, body.reachedKey()) || has(player, body.discoveryKey()) || destination(body).filter(dest ->
                here.equals(dest.dimension()) || has(player,dest.landingKey()) || has(player,dest.discovery())).isPresent());
    }

    @Override public void onAnyPlayerTargetDiscovered(BiConsumer<ServerPlayer, ResourceLocation> discovered) {
        SkyEvents.VENT_FOUND.register((player, id, dest) -> discovered.accept(player, DEPTHS));
        SkyEvents.RIFT_FOUND.register((player, id, dest) -> discovered.accept(player, RIFT));
        SpaceEvents.BODY_DISCOVERED.register((player, ship, body) -> discovered.accept(player, body.id()));
        SkyEvents.BODY_DISCOVERED.register((player, id, kind) -> discovered.accept(player, id));
    }

    private static void observeJournal(Consumer<ServerPlayer> refresh) {
        JournalEvents.KEY_GRANTED.register((player, key) -> refresh.accept(player));
        JournalEvents.NODE_COMPLETED.register((player, node) -> refresh.accept(player));
    }

    @Override
    public Optional<PilotedShipInfo> getPilotedShipInSpace(ServerPlayer player) {
        Entity ship = Ships.of(player);
        if (ship == null || !Ships.is(ship) || Ships.pilot(ship) != player || !Ships.inSpace(ship)) return Optional.empty();
        var space = ship.level().dimension();
        var pos = ship.position();
        return Optional.of(new PilotedShipInfo(ship, space, pos, Optional.ofNullable(Space.nearest(space, pos)).map(SpaceBody::id)));
    }

    public static net.minecraft.world.item.ItemStack shipDisplay(ResourceLocation form) {
        return Ships.isForm(form) ? Ships.stack(form) : net.minecraft.world.item.ItemStack.EMPTY;
    }

    private static boolean denied(ServerPlayer player,String reason) {
        player.displayClientMessage(Component.translatable("dock.unbound_mega."+reason),true);
        return false;
    }

    private static BlockPos landing(ServerLevel zone,BlockPos start) {
        for(int r=0;r<=4;r++) {
            for(int i=0;i<Math.max(1,8*r);i++) {
                int side=i/Math.max(1,2*r), step=i-side*2*r;
                var candidate=switch(side) {
                    case 0 -> start.offset(step-r,0,-r);
                    case 1 -> start.offset(r,0,step-r);
                    case 2 -> start.offset(r-step,0,r);
                    default -> start.offset(-r,0,r-step);
                };
                if(TravelNetwork.safe(zone,candidate)) return candidate;
            }
        }
        return null;
    }

    @Override public boolean dockShipToZone(ServerPlayer player, Entity ship, ResourceLocation megaId) {
        if (player == null || ship == null || !player.isAlive() || player.isSpectator()) return false;
        var def = ENGINE.definitions().stream().filter(entry -> entry.id().equals(megaId)).findFirst().orElse(null);
        var zone = player.server.getLevel(OrbitalZones.DIMENSION);
        if (def == null || zone == null || !ship.isAlive() || ship.level() != player.level()
                || ship.isPassenger() || ship.getPassengers().stream().anyMatch(other -> other != player)
                || getPilotedShipInSpace(player).filter(info -> info.ship() == ship).isEmpty()
                ) return denied(player,"ship");
        if(!TravelNetwork.inRange(this,def,ship)) return denied(player,"range");
        var layout = dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def);
        var berth = layout.berthPos(OrbitalZones.center(def));
        zone.getChunkAt(berth);
        var feet = landing(zone, berth);
        if (feet == null) {
            var arr = layout.arrivalPos(OrbitalZones.center(def));
            zone.getChunkAt(arr);
            feet = landing(zone, arr);
        }
        if(feet==null) return denied(player,"blocked");
        var form = Ships.form(ship);
        var data = new CompoundTag();
        if (form == null || !ship.save(data)) return denied(player,"save");
        data.remove("Passengers");
        var record = new CompoundTag();
        record.put("ship", data);
        record.putString("form", form.toString());
        record.putString("space", ship.level().dimension().location().toString());
        record.putString("station", megaId.toString());
        record.putDouble("x", ship.getX());
        record.putDouble("y", ship.getY());
        record.putDouble("z", ship.getZ());
        record.putFloat("yaw", ship.getYRot());
        record.putFloat("pitch", ship.getXRot());
        var ledger = DockingLedger.get(player.server);
        if (!ledger.reserve(player.getUUID(), record)) return denied(player,"occupied");
        boolean docked = false;
        try {
            player.stopRiding();
            if (player.isPassenger()) return denied(player,"transfer");
            player.teleportTo(zone, feet.getX() + .5, feet.getY(), feet.getZ() + .5, 0, 0);
            if (player.level() != zone || !Orbit.within(player.position(), feet.getCenter(), 3)) return denied(player,"transfer");
            player.fallDistance = 0;
            player.setDeltaMovement(Vec3.ZERO);
            ship.discard();
            docked = true;
            return true;
        } finally {
            if (!docked && !ship.isRemoved()) {
                ledger.release(player.getUUID(),megaId.toString());
                if (player.level() == ship.level() && !player.isPassenger()) player.startRiding(ship, true);
            }
        }
    }

    @Override public boolean undockShipToSpace(ServerPlayer player, ResourceLocation megaId) {
        if (player == null || !player.isAlive() || player.isSpectator()) return false;
        if (player.isPassenger() || !TravelNetwork.atBerth(player, megaId)) return false;
        var ledger = DockingLedger.get(player.server);
        var record = ledger.berth(player.getUUID(),megaId.toString());
        if (!megaId.toString().equals(record.getString("station"))) return false;
        var dimension = ResourceLocation.tryParse(record.getString("space"));
        if (dimension == null) return false;
        var world = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (world == null || !Space.isSpace(world)) return false;
        var pos = new Vec3(record.getDouble("x"), record.getDouble("y"), record.getDouble("z"));
        world.getChunkAt(BlockPos.containing(pos));
        var data = record.getCompound("ship");
        if (!data.hasUUID("UUID") || world.getEntity(data.getUUID("UUID")) != null) return false;
        var ship = EntityType.create(data, world).orElse(null);
        if (ship == null || !Ships.is(ship) || !record.getString("form").equals(String.valueOf(Ships.form(ship)))) return false;
        ship.moveTo(pos.x, pos.y, pos.z, record.getFloat("yaw"), record.getFloat("pitch"));
        if (!world.getWorldBorder().isWithinBounds(ship.blockPosition()) || !world.noCollision(ship)
                || !world.addFreshEntity(ship)) return false;
        var origin = player.serverLevel();
        var start = player.position();
        boolean departed = false;
        try {
            player.teleportTo(world, pos.x, pos.y, pos.z, ship.getYRot(), 0);
            if (player.level() != world || !Orbit.within(player.position(), pos, 3) || !player.startRiding(ship, true)
                    || Ships.pilot(ship) != player) return false;
            ledger.release(player.getUUID(),megaId.toString());
            departed = true;
            return true;
        } finally {
            if (!departed) {
                ship.discard();
                if (player.level() == world) player.teleportTo(origin, start.x, start.y, start.z, 0, 0);
            }
        }
    }

    @Override
    public void registerGravityZone(ResourceKey<Level> dimension, Vec3 center, double radius, float gravity) {
        MegaAddon.request(dimension, center, radius, gravity);
    }

    @Override
    public void maintainPressurizedSphere(ServerLevel level, BlockPos corePos, Vec3 center, double radius) {
        Environment.holdAirSphere(level, corePos, center, radius);
        int half = dev.modmind.unbound_mega.core.realm.OrbitalZones.STRIDE / 2;
        for (var player : level.players()) {
            if (player.isCreative() || player.isSpectator() || !player.isAlive()) continue;
            var offset = player.blockPosition().subtract(corePos);
            if (offset.getX() < -half || offset.getX() >= half || offset.getZ() < -half || offset.getZ() >= half
                    || player.position().distanceToSqr(center) <= radius * radius || Environment.breathes(player)) continue;
            var data = player.getPersistentData();
            String key = "unbound_mega:last_vacuum";
            long elapsed = level.getGameTime()-data.getLong(key);
            if (data.contains(key) && elapsed>=0 && elapsed<20) continue;
            data.putLong(key,level.getGameTime());
            player.hurt(level.damageSources().drown(),2f);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("station.unbound_mega.vacuum")
                    .withStyle(net.minecraft.ChatFormatting.RED),true);
        }
    }

    @Override
    public void releasePressurizedSphere(ServerLevel level, BlockPos corePos) {
        Environment.releaseAir(level, corePos);
    }

    @Override
    public void showClientNotice(Component message, NoticeLevel level) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientBridge.show(message, level);
    }

    private static final class ClientBridge {
        static void show(Component message, NoticeLevel level) {
            net.minecraft.client.Minecraft.getInstance().execute(() ->
                    me.moltea.unbound.api.client.ClientNotices.show(switch (level) {
                        case INFO -> me.moltea.unbound.api.notice.NoticeKind.HINT;
                        case SUCCESS -> me.moltea.unbound.api.notice.NoticeKind.DONE;
                        case WARNING -> me.moltea.unbound.api.notice.NoticeKind.WARN;
                        case ERROR -> me.moltea.unbound.api.notice.NoticeKind.DENY;
                    }, message));
        }
    }
}
