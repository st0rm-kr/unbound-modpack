package dev.modmind.unbound_mega.core.travel;

import dev.modmind.unbound_mega_api.compat.UnboundPort;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;
import static dev.modmind.unbound_mega.core.realm.OrbitalZones.*;

public final class TravelNetwork {
    private static final WeakHashMap<ServerPlayer, CompoundTag> SENT = new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer, Integer> LAST = new WeakHashMap<>();
    public static volatile CompoundTag view = new CompoundTag();
    public static volatile Transit transit = Transit.NONE;

    public record Transit(int direction,long start,String fromLabel,String toLabel,String channelMode) implements CustomPacketPayload {
        public static final Transit NONE=new Transit(0,0,"","","");
        public static final StreamCodec<FriendlyByteBuf,Transit> CODEC=StreamCodec.of((buf,p)->{
            buf.writeByte(p.direction);
            buf.writeLong(p.start);
            buf.writeUtf(p.fromLabel,512);
            buf.writeUtf(p.toLabel,512);
            buf.writeUtf(p.channelMode,64);
        },buf->new Transit(buf.readByte(),buf.readLong(),buf.readUtf(512),buf.readUtf(512),buf.readUtf(64)));
        static final Type<Transit> TYPE = new Type<>(ResourceLocation.parse("unbound_mega:transit"));
        public Type<Transit> type() { return TYPE; }
    }

    // Signs distinguish outbound and return. Magnitudes 1/2/3 mean lift, arrival, ship.
    public static void lift(ServerPlayer player,int direction,ResourceLocation station,ResourceLocation ground) {
        String planet=dimensionLabel(ground);
        send(player,direction,direction>0?planet:"轨道空间",direction>0?stationLabel(station):planet,"轨道转运");
    }
    public static void warp(ServerPlayer player,ResourceLocation fromDim,ResourceLocation toDim,String targetLabel) {
        send(player,3,dimensionLabel(fromDim),targetLabel==null || targetLabel.isBlank() ? dimensionLabel(toDim) : targetLabel,"空间折跃");
    }
    public static void cancel(ServerPlayer player) { PacketDistributor.sendToPlayer(player,Transit.NONE); }
    private static void send(ServerPlayer player,int direction,String from,String to,String mode) {
        PacketDistributor.sendToPlayer(player,new Transit(direction,player.level().getGameTime(),from,to,mode));
    }
    private static String dimensionLabel(ResourceLocation dim) {
        return switch(dim.toString()) {
            case "minecraft:overworld" -> "主世界";
            case "minecraft:the_end" -> "末地";
            case "unbound:solar_system" -> "太阳系";
            case "unbound:thalassia_system" -> "塔拉西亚星系";
            case "unbound:proxima_system" -> "比邻星星系";
            case "unbound:kepheus_system" -> "刻甫斯星系";
            case "unbound:interrift" -> "裂隙间域";
            case "unbound:interstellar" -> "星际深空";
            case "unbound_mega:ringworld" -> "环世界巨构";
            default -> dim.toString();
        };
    }
    private static String stationLabel(ResourceLocation id) {
        return switch(id.toString()) {
            case "unbound_mega:earth_orbital_hub" -> "地球 · 轨道中枢";
            case "unbound_mega:sun_dyson_ring" -> "戴森中枢控制站";
            default -> id.toString();
        };
    }

    public record View(CompoundTag data) implements CustomPacketPayload {
        static final Type<View> TYPE = new Type<>(ResourceLocation.parse("unbound_mega:orbit"));
        public Type<View> type() { return TYPE; }
    }

    public record Dock(ResourceLocation id) implements CustomPacketPayload {
        static final Type<Dock> TYPE = new Type<>(ResourceLocation.parse("unbound_mega:dock"));
        public Type<Dock> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registry = event.registrar("1");
        registry.playToClient(Transit.TYPE, Transit.CODEC, (packet, context) -> transit = packet);
        registry.playToClient(View.TYPE, StreamCodec.<FriendlyByteBuf, View>of((buf, packet) -> buf.writeNbt(packet.data),
                buf -> new View(buf.readNbt())), (packet, context) -> view = packet.data);
        registry.playToServer(Dock.TYPE, StreamCodec.<FriendlyByteBuf, Dock>of((buf, packet) -> buf.writeResourceLocation(packet.id),
                buf -> new Dock(buf.readResourceLocation())), (packet, context) -> request((ServerPlayer) context.player(), packet.id));
    }

    private static void request(ServerPlayer player, ResourceLocation id) {
        int now = player.server.getTickCount();
        if (!player.isAlive() || player.isSpectator() || now - LAST.getOrDefault(player, -20) < 10) return;
        LAST.put(player, now);
        var port = ENGINE.port();
        var origin=player.level().dimension();
        boolean leaving=origin==DIMENSION;
        var pilot=leaving ? null : port.getPilotedShipInSpace(player).orElse(null);
        boolean success=leaving ? port.undockShipToSpace(player,id)
                : pilot!=null && port.dockShipToZone(player,pilot.ship(),id);
        if (success) {
            String system=dimensionLabel((leaving?player.level().dimension():origin).location());
            String station=stationLabel(id);
            send(player,leaving?-3:3,leaving?station:system,leaving?system:station,"泊位对接");
            player.playNotifySound(SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, .8f, .65f);
        } else if (leaving || pilot==null) player.displayClientMessage(Component.translatable("dock.unbound_mega.denied"), true);
        sync(player);
    }

    public static boolean safe(ServerLevel level, BlockPos feet) {
        return level.getWorldBorder().isWithinBounds(feet) && level.isEmptyBlock(feet) && level.isEmptyBlock(feet.above())
                && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
    }

    public static boolean atBerth(ServerPlayer player, ResourceLocation id) {
        if (player.level().dimension() != DIMENSION) return false;
        var def = ENGINE.zones().at(player.blockPosition());
        if (def == null || !def.id().equals(id)) return false;
        var layout = dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def);
        return Orbit.within(player.position(), layout.berthPos(center(def)).getCenter(), layout.berthRadius())
                || Orbit.within(player.position(), layout.arrivalPos(center(def)).getCenter(), 14);
    }

    private record Site(String space,Vec3 center,double bodyRadius,double radius,double speed,double dockRadius,Vec3 pos) {}

    private static Site site(UnboundPort port,MegastructureDef def,Entity entity,boolean anySpace) {
        String type=def.type().getPath();
        boolean domain=type.equals("mantle_drill") || type.equals("wormhole_tap");
        var orbit=def.spaceAnchor();
        var body=port.findBody(domain ? ResourceLocation.parse("unbound:earth") : def.hostBody()).orElse(null);
        if (body==null || (!anySpace && entity.level().dimension()!=DIMENSION && body.space()!=entity.level().dimension()) || (domain
                ? !body.space().location().toString().equals("unbound:solar_system")
                : !orbit.spaceDimension().equals(body.space().location()))) return null;
        boolean mid=ENGINE.state().projects().stream().anyMatch(p -> p.id().equals(def.id()) && p.orbitRole().name().equals("MID_ORBIT"));
        double radius=Orbit.radius(type,orbit.orbitRadius(),body.radius(),mid);
        double dock = switch(type) {
            case "dyson_ring","stellar_forge" -> 200.0;
            case "wormhole_tap" -> 150.0;
            default -> 110.0;
        };
        return new Site(body.space().location().toString(),body.center(),body.radius(),radius,0,dock,
                Orbit.position(type,body.center(),radius,Orbit.angle(def.id().toString())));
    }

    private static Site site(UnboundPort port,MegastructureDef def,Entity entity) {
        return site(port, def, entity, false);
    }

    private static CompoundTag encodeRing(ServerPlayer player, MegastructureDef def, Site site, int stage) {
        var ring=new CompoundTag();
        ring.putString("id",def.id().toString());
        ring.putString("spaceDim",site.space);
        ring.putString("nameKey",def.id().toLanguageKey("mega"));
        ring.putString("type",def.type().getPath());
        ring.putInt("stage",stage);
        ring.putBoolean("dockable",dockable(def));
        ring.putString("hostBody",def.hostBody().toString());
        ring.putString("hostName",def.hostBody().toLanguageKey("body"));
        ring.putLong("powerRate",def.type().getPath().equals("dyson_ring")?ENGINE.generation().power():0);
        ring.putInt("oreRate",dev.modmind.unbound_mega.machine.Throughput.rate(player.server,def.id()));
        ring.putInt("total",def.stages().size());
        ring.putDouble("x",site.pos.x);
        ring.putDouble("y",site.pos.y);
        ring.putDouble("z",site.pos.z);
        ring.putDouble("bodyX",site.center.x);
        ring.putDouble("bodyY",site.center.y);
        ring.putDouble("bodyZ",site.center.z);
        ring.putDouble("bodyRadius",site.bodyRadius);
        ring.putDouble("radius",site.radius);
        ring.putDouble("speed",site.speed);
        ring.putDouble("dockRadius",site.dockRadius);
        ring.putLong("sails",ENGINE.generation().sails());
        ring.putLong("nodes",ENGINE.generation().nodes());
        return ring;
    }

    private static CompoundTag encodeRingworldHalo(UnboundPort port) {
        var sun = port.findBody(ResourceLocation.parse("unbound:sun")).orElse(null);
        if (sun == null) return null;
        var pos = dev.modmind.unbound_mega.compat.unbound.MegaAddon.RINGWORLD_GATEWAY_POS;
        double orbitR = dev.modmind.unbound_mega.compat.unbound.MegaAddon.RINGWORLD_ORBIT_RADIUS;
        var ring = new CompoundTag();
        ring.putString("id", "unbound_mega:ringworld");
        ring.putString("spaceDim", sun.space().location().toString());
        ring.putString("nameKey", "dimension.unbound_mega.ringworld");
        ring.putString("type", "ringworld");
        ring.putInt("stage", 3);
        ring.putBoolean("dockable", true);
        ring.putString("hostBody", "unbound:sun");
        ring.putString("hostName", "body.unbound.sun");
        ring.putLong("powerRate", 0);
        ring.putInt("oreRate", 0);
        ring.putInt("total", 3);
        ring.putDouble("x", sun.center().x + pos.x);
        ring.putDouble("y", sun.center().y + pos.y);
        ring.putDouble("z", sun.center().z + pos.z);
        ring.putDouble("bodyX", sun.center().x);
        ring.putDouble("bodyY", sun.center().y);
        ring.putDouble("bodyZ", sun.center().z);
        ring.putDouble("bodyRadius", sun.radius());
        ring.putDouble("radius", orbitR);
        ring.putDouble("speed", 0);
        ring.putDouble("dockRadius", dev.modmind.unbound_mega.compat.unbound.MegaAddon.RINGWORLD_BODY_RADIUS + 60.0);
        ring.putLong("sails", 0);
        ring.putLong("nodes", 0);
        return ring;
    }

    private static ListTag collectRings(ServerPlayer player, UnboundPort port, String spaceFilter) {
        var rings = new ListTag();
        for (var def : ENGINE.definitions()) {
            int stage=ENGINE.state().view(def.id()).currentStage();
            if (stage<1 && !(def.type().getPath().equals("dyson_ring")
                    && (ENGINE.generation().sails()>0 || ENGINE.generation().nodes()>0))) continue;
            var site=site(port,def,player,true);
            if (site==null) continue;
            if (spaceFilter!=null && !spaceFilter.equals(site.space)) continue;
            rings.add(encodeRing(player, def, site, stage));
        }
        var rw = encodeRingworldHalo(port);
        if (rw != null && (spaceFilter == null || spaceFilter.equals(rw.getString("spaceDim")))) {
            rings.add(rw);
        }
        return rings;
    }

    private static boolean dockable(MegastructureDef def) {
        return ENGINE.state().view(def.id()).currentStage() >= def.stages().size();
    }

    public static boolean inRange(UnboundPort port, MegastructureDef def, Entity ship) {
        var site=site(port,def,ship);
        return ship.level().dimension()!=DIMENSION && site!=null && dockable(def) && Orbit.within(ship.position(),site.pos,site.dockRadius);
    }

    public static boolean knowsStation(ServerPlayer player, Vec3 center) {
        if (player == null || center == null || ENGINE == null || ENGINE.state() == null) return false;
        var port = ENGINE.port();
        if (!port.isSpaceDimension(player.level().dimension())) return false;
        for (var def : ENGINE.definitions()) {
            if (ENGINE.state().view(def.id()).currentStage() < 1) continue;
            var s = site(port, def, player);
            if (s != null && s.pos.distanceToSqr(center) <= 128.0 * 128.0) return true;
        }
        return false;
    }

    public static void sync(ServerPlayer player) {
        var dimension = player.level().dimension();
        var tag = new CompoundTag();
        tag.putString("world", dimension.location().toString());
        tag.putBoolean("rift", ENGINE.definitions().stream().anyMatch(def -> def.type().getPath().equals("wormhole_tap")
                && ENGINE.state().commissioned(def.id())));
        boolean drillReady = ENGINE.definitions().stream().anyMatch(def -> def.type().getPath().equals("mantle_drill")
                && ENGINE.state().view(def.id()).currentStage() >= def.stages().size());
        tag.putBoolean("drill", drillReady);
        if (drillReady && (dimension == net.minecraft.world.level.Level.NETHER
                || dimension == net.minecraft.world.level.Level.OVERWORLD)) {
            dev.modmind.unbound_mega.machine.Anchors.pruneStaleAnchors(player.server);
            var drillSites = new ListTag();
            if (dimension == net.minecraft.world.level.Level.NETHER) {
                var ownNether = ENGINE.state().netherDrillAnchors();
                for (var ow : ENGINE.state().overworldDrillAnchors()) {
                    int nx = ow.getX() >> 3, nz = ow.getZ() >> 3;
                    boolean overlap = ownNether.stream().anyMatch(n ->
                            Math.abs(n.getX() - nx) <= 12 && Math.abs(n.getZ() - nz) <= 12);
                    if (overlap) continue;
                    var siteTag = new CompoundTag();
                    siteTag.putInt("x", nx);
                    siteTag.putInt("z", nz);
                    siteTag.putInt("groundY", 32);
                    drillSites.add(siteTag);
                }
            } else {
                var ownOverworld = ENGINE.state().overworldDrillAnchors();
                var owLevel = player.serverLevel();
                for (var np : ENGINE.state().netherDrillAnchors()) {
                    int ox = np.getX() << 3, oz = np.getZ() << 3;
                    boolean overlap = ownOverworld.stream().anyMatch(o ->
                            Math.abs(o.getX() - ox) <= 12 && Math.abs(o.getZ() - oz) <= 12);
                    if (overlap) continue;
                    int groundY = 64;
                    var probe = new BlockPos(ox, 64, oz);
                    if (owLevel.hasChunkAt(probe)) {
                        groundY = Math.max(owLevel.getMinBuildHeight() + 8,
                                owLevel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ox, oz));
                    }
                    var siteTag = new CompoundTag();
                    siteTag.putInt("x", ox);
                    siteTag.putInt("z", oz);
                    siteTag.putInt("groundY", groundY);
                    drillSites.add(siteTag);
                }
            }
            if (!drillSites.isEmpty()) tag.put("drillSites", drillSites);
        }
        var port = ENGINE.port();
        if (dimension == DIMENSION) {
            var def = ENGINE.zones().at(player.blockPosition());
            if (def != null) {
                var sky = def.skybox();
                var site=site(port,def,player);
                if(site!=null) {
                    tag.putString("currentId",def.id().toString());
                    tag.putString("spaceDim",site.space);
                    tag.putString("machineType",def.type().getPath());
                    tag.putDouble("rotationSpeed",sky.rotationSpeed());
                    tag.putDouble("stationX",site.pos.x);
                    tag.putDouble("stationY",site.pos.y);
                    tag.putDouble("stationZ",site.pos.z);
                    tag.putDouble("bodyX",site.center.x);
                    tag.putDouble("bodyY",site.center.y);
                    tag.putDouble("bodyZ",site.center.z);
                    tag.putDouble("bodyRadius",site.bodyRadius);
                    tag.put("rings", collectRings(player, port, site.space));
                }
                tag.putInt("slot", def.zone().slotIndex());
                tag.putString("preset", sky.preset().getPath());
                tag.putString("machine", def.type().getPath());
                tag.putString("texture", sky.planetTexture().toString());
                if (def.type().getPath().equals("dyson_ring")) {
                    var reading = ENGINE.generation();
                    tag.putInt("stage", reading.stage());
                    tag.putLong("sails", reading.sails());
                    tag.putLong("nodes", reading.nodes());
                }
                tag.putDouble("scale", sky.planetScale());
                tag.putDouble("speed", sky.rotationSpeed());
                if (sky.hasExtractionBeam()) tag.putInt("beam", Integer.decode(sky.beamColor()));
                var form = DockingLedger.get(player.server).displayForm(player.getUUID(), def.id().toString());
                if (!form.isEmpty()) {
                    tag.putString("form", form);
                    if (atBerth(player, def.id())) tag.putString("target", def.id().toString());
                }
            }
        } else if (port.isSpaceDimension(dimension)) {
            var pilot = port.getPilotedShipInSpace(player).orElse(null);
            tag.putBoolean("pilot",pilot!=null);
            var rings = new ListTag();
            double closest = Double.POSITIVE_INFINITY;
            for (var def : ENGINE.definitions()) {
                int stage=ENGINE.state().view(def.id()).currentStage();
                if (stage<1 && !(def.type().getPath().equals("dyson_ring")
                        && (ENGINE.generation().sails()>0 || ENGINE.generation().nodes()>0))) continue;
                var site=site(port,def,player);
                if (site==null) continue;
                var ring=encodeRing(player, def, site, stage);
                rings.add(ring);
                if (pilot==null || stage<1) continue;
                double distance=pilot.position().distanceTo(site.pos);
                if (distance <= site.dockRadius && distance < closest) {
                    closest = distance;
                    tag.remove("target");
                    tag.remove("unfinishedTarget");
                    if (ring.getBoolean("dockable")) tag.putString("target",def.id().toString());
                    else tag.put("unfinishedTarget",ring.copy());
                }
            }
            var rw = encodeRingworldHalo(port);
            if (rw != null && dimension.location().toString().equals(rw.getString("spaceDim"))) {
                rings.add(rw);
            }
            tag.put("rings", rings);
        } else if (dimension == dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION
                || dimension.location().getNamespace().equals("unbound")) {
            // Ship cabin (unbound:aboard), freighter interior, and Ringworld also mirror space megastructures & Dyson Shell outside windows!
            tag.put("rings", collectRings(player, port, null));
        }
        if (!tag.equals(SENT.put(player, tag))) PacketDistributor.sendToPlayer(player, new View(tag));
    }
}
