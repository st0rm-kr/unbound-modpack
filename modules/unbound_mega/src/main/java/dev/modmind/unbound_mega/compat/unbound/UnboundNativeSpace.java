package dev.modmind.unbound_mega.compat.unbound;

import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import dev.modmind.unbound_mega.client.render.OrbitalClient;
import me.moltea.unbound.client.space.SystemMapScreen;
import me.moltea.unbound.space.SpaceMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.lang.reflect.Constructor;
import java.util.*;
import java.util.function.Supplier;

public final class UnboundNativeSpace {
    private static final Map<String,CompoundTag> metadata=new LinkedHashMap<>();
    private static final List<SpaceMap.Body> marks=new ArrayList<>();
    private static CompoundTag snapshot;
    private static String language;

    static Vec3 position(CompoundTag t) {
        return new Vec3(t.getDouble("x"),t.getDouble("y"),t.getDouble("z"));
    }
    private static Component name(CompoundTag t) { return Component.translatable(t.getString("nameKey")); }
    private static void refresh() {
        var view=TravelNetwork.view;
        String locale=Minecraft.getInstance().getLanguageManager().getSelected();
        if(view==snapshot && locale.equals(language)) return;
        snapshot=view;
        language=locale;
        metadata.clear();
        marks.clear();
        for(var entry:view.getList("rings",10)) {
            var t=(CompoundTag)entry;
            if(t.getInt("stage")<1) continue;
            if("ringworld".equals(t.getString("type")) && t.getBoolean("dockable")) continue;
            var p=position(t);
            var body=SpaceMap.mark("mega",p.x,p.y,p.z,t.getDouble("dockRadius")*.55,name(t).getString());
            metadata.put(body.id(),t);
            marks.add(body);
        }
    }
    public static List<SpaceMap.Body> candidates(ClientLevel level,List<SpaceMap.Body> original) {
        if(level==null) return original;
        boolean ringworldBuilt = dev.modmind.unbound_mega.core.realm.RingworldGate.isClientBuilt();
        var filtered = new ArrayList<SpaceMap.Body>(original.size() + marks.size());
        for (var b : original) {
            if (!ringworldBuilt && MegaAddon.isRingworldBody(b.id(), b.center())) continue;
            filtered.add(b);
        }
        if(!matches(level.dimension())) return filtered;
        refresh();
        if(!marks.isEmpty()) filtered.addAll(marks);
        return filtered;
    }
    public static SpaceMap.Body hover(SpaceMap.Body best) {
        var game=Minecraft.getInstance();
        var level=game.level;
        if(level==null || !matches(level.dimension())) return best;
        refresh();
        if(marks.isEmpty()) return best;
        var eye=me.moltea.unbound.client.space.SpaceEye.position();
        var lookVec=game.gameRenderer.getMainCamera().getLookVector();
        var look=new Vec3(lookVec.x(),lookVec.y(),lookVec.z());
        double zoom=Math.max(1.0,me.moltea.unbound.client.space.SpaceZoom.magnification());
        double markAim=2.5/zoom;
        double bestDist=best==null?Double.POSITIVE_INFINITY:best.center().distanceTo(eye);
        double bestAngle=Double.POSITIVE_INFINITY;
        SpaceMap.Body picked=best;
        for(var mark:marks) {
            var delta=mark.center().subtract(eye);
            double dist=delta.length();
            if(dist<1e-4) continue;
            double dot=Math.max(-1.0,Math.min(1.0,delta.scale(1.0/dist).dot(look)));
            double angle=Math.toDegrees(Math.acos(dot));
            double cap=Math.toDegrees(Math.asin(Math.min(1.0,Math.max(60.0,mark.radius()*1.4)/dist)));
            if(angle>=Math.max(markAim,cap)) continue;
            // Megastructure beats background planets/stars whenever it sits closer along the sightline.
            boolean closer=picked==null || dist<bestDist || (picked.id().startsWith("mark:mega:") && angle<bestAngle);
            if(closer) {
                picked=mark;
                bestDist=dist;
                bestAngle=angle;
            }
        }
        return picked;
    }
    private static boolean matches(ResourceKey<Level> dimension) {
        return dimension!=null && dimension.location().toString().equals(TravelNetwork.view.getString("world"));
    }
    private static CompoundTag lookup(SpaceMap.Body body) {
        if(body==null || !body.id().startsWith("mark:mega:")) return null;
        refresh();
        return metadata.get(body.id());
    }
    static String tr(String key,Object... args) {
        return Component.translatable("dock.unbound_mega."+key,args).getString();
    }
    static String stage(CompoundTag t) { return t.getInt("stage")+"/"+t.getInt("total"); }
    static int accent(CompoundTag t) {
        return switch(t.getString("type")) {
            case "stellar_forge","dyson_ring" -> 0xffffbe50;
            case "wormhole_tap" -> 0xffbd89ff;
            default -> 0xff66e6f2;
        };
    }
    public static Component kind(SpaceMap.Body body) {
        var t=lookup(body);
        return t==null?null:name(t).copy().append(" · "+tr(t.getBoolean("dockable")?"done":"stage")+" "+stage(t));
    }
    public static Object[] verdict(SpaceMap.Body body,me.moltea.unbound.space.ShipEntity ship,double surfaceDistance) {
        var t=lookup(body);
        if(t==null) return null;
        if(!t.getBoolean("dockable")) return new Object[]{Component.literal(tr("build",stage(t))),0xffe8a444};
        // SpaceZoom supplies distance to the mark surface. Docking uses ship to station center.
        double distance=ship==null?surfaceDistance+body.radius():((net.minecraft.world.entity.Entity)(Object)ship).position().distanceTo(position(t));
        if(distance<=t.getDouble("dockRadius"))
            return new Object[]{Component.literal(tr("ready")+" · "+tr("dock",OrbitalClient.dockKey())),0xff66e6f2};
        String stat=switch(t.getString("type")) {
            case "dyson_ring" -> tr("power",t.getLong("powerRate"));
            case "stellar_forge" -> tr("forge");
            case "orbital_harvester","mantle_drill","wormhole_tap" -> tr("ore",t.getInt("oreRate"));
            default -> tr("ready");
        };
        boolean canWarp=distance-body.radius()>me.moltea.unbound.space.ShipJump.MINIMUM;
        String travel=canWarp?tr("jump","`"):tr("fly");
        return new Object[]{Component.literal(tr("done")+" · "+travel+" · "+stat),0xff7be8d8};
    }

    // The native screen owns the package-private record and enum. Resolve once on first F8.
    private static final class MapItem {
        static final Constructor<?> ITEM;
        static final Object STATION;
        static {
            try {
                var kind=Class.forName(SystemMapScreen.class.getName()+"$Kind");
                STATION=Arrays.stream(kind.getEnumConstants()).filter(k->((Enum<?>)k).name().equals("STATION")).findFirst().orElseThrow();
                ITEM=Class.forName(SystemMapScreen.class.getName()+"$Item").getDeclaredConstructor(
                        String.class,kind,Vec3.class,double.class,int.class,Component.class,Component.class,
                        Supplier.class,int.class,long.class,SpaceMap.Body.class);
                ITEM.setAccessible(true);
            } catch(ReflectiveOperationException ex) { throw new ExceptionInInitializerError(ex); }
        }
    }
    public static void gather(ResourceKey<Level> space,List<Object> items,java.util.function.Function<SpaceMap.Body,String> mapId) {
        if(!matches(space)) return;
        refresh();
        for(var body:marks) {
            var t=metadata.get(body.id());
            var detail=Component.literal(t.getBoolean("dockable")?tr("stage")+" "+stage(t)+" · "+tr("ready"):tr("build",stage(t)));
            try {
                items.add(MapItem.ITEM.newInstance(mapId.apply(body),MapItem.STATION,position(t),t.getDouble("dockRadius"),
                        accent(t),name(t),detail,(Supplier<SpaceMap.Body>)()->body,80,-1L,null));
            } catch(ReflectiveOperationException ex) { throw new IllegalStateException("Unbound map item",ex); }
        }
    }

    private static ResourceKey<Level> lastStationSpace;

    public static ResourceKey<Level> space(ClientLevel level) {
        if(level==null) return null;
        if(level.dimension()==dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION) {
            return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("unbound:solar_system"));
        }
        if(level.dimension()!=OrbitalZones.DIMENSION) {
            lastStationSpace=null;
            return null;
        }
        if(matches(level.dimension())) {
            var id=ResourceLocation.tryParse(TravelNetwork.view.getString("spaceDim"));
            if(id!=null) {
                lastStationSpace=ResourceKey.create(Registries.DIMENSION,id);
                return lastStationSpace;
            }
        }
        return lastStationSpace;
    }
    private static Vec3 vector(CompoundTag t,String key) {
        return new Vec3(t.getDouble(key+"X"),t.getDouble(key+"Y"),t.getDouble(key+"Z"));
    }
    public static Quaternionf rotation() {
        var game=Minecraft.getInstance();
        if(game.level==null) return null;
        if(game.level.dimension()==dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION) {
            // Inside the Ringworld inner surface: Sun & Dyson Shell shine dead-center overhead at zenith!
            float angle=(float)(((game.level.getGameTime()+game.getTimer().getGameTimeDeltaPartialTick(false))*0.00012)%(2*Math.PI));
            return new Quaternionf().rotateY(angle);
        }
        if(space(game.level)==null || !TravelNetwork.view.contains("stationX")) return null;
        var t=TravelNetwork.view;
        var inward=vector(t,"body").subtract(vector(t,"station")).normalize().toVector3f();
        float angle=(float)(((game.level.getGameTime()+game.getTimer().getGameTimeDeltaPartialTick(false))
                *t.getDouble("rotationSpeed")*.002)%(2*Math.PI));
        var q=new Quaternionf().rotationY(angle);
        if(!t.getString("machineType").equals("stellar_forge")) q.rotateX(.48f);
        return q.mul(new Quaternionf().rotationTo(inward,new Vector3f(0,-1,0)));
    }
    public record BodySphere(Vec3 center, double radius) {}

    public static List<BodySphere> bodies(ResourceKey<Level> spaceKey) {
        if (spaceKey == null) return List.of();
        var list = new ArrayList<BodySphere>();
        for (var b : SpaceMap.bodies(spaceKey)) {
            if (!SpaceMap.isMark(b) && b.radius() > 1.0) {
                if (MegaAddon.isRingworldBody(b.id(), b.center())) {
                    continue;
                }
                list.add(new BodySphere(b.center(), b.radius()));
            }
        }
        return list;
    }

    public static boolean isSpace(ResourceKey<Level> dimension) {
        return dimension != null && SpaceMap.isSpace(dimension);
    }

    private static java.lang.reflect.Method plainCheck;
    private static java.lang.reflect.Field plainSkiesField;
    private static boolean plainLookupDone;
    private static String cachedPackName;
    private static long cachedPackMtime = Long.MIN_VALUE;
    private static boolean cachedMegaShaderSupported;
    private static String warnedUnsupportedPack;

    /**
     * Checks whether the currently active Iris shaderpack contains our world_unbound_space
     * deep-space pipeline (ComplementaryUnbound, Photon, Bliss-Voxy, Solas).
     * Unpatched third-party packs discard or overwrite Unbound's sky and cause Hall-of-Mirrors
     * ghosting, so we safely fall back to Unbound's clean plain-space pipeline in megastructure
     * dimensions while keeping full shaders active on all planetary dimensions!
     */
    public static boolean activeShaderSupportsMegaSpace() {
        try {
            Class<?> irisCls = Class.forName("net.irisshaders.iris.Iris");
            String packName = (String) irisCls.getMethod("getCurrentPackName").invoke(null);
            if (packName == null || packName.isBlank()) {
                cachedPackName = "";
                cachedPackMtime = Long.MIN_VALUE;
                cachedMegaShaderSupported = false;
                return false;
            }
            java.nio.file.Path dir = (java.nio.file.Path) irisCls.getMethod("getShaderpacksDirectory").invoke(null);
            java.nio.file.Path entry = dir != null ? dir.resolve(packName) : null;
            long mtime = (entry != null && java.nio.file.Files.exists(entry))
                    ? java.nio.file.Files.getLastModifiedTime(entry).toMillis() : Long.MIN_VALUE;
            if (packName.equals(cachedPackName) && mtime == cachedPackMtime) {
                return cachedMegaShaderSupported;
            }
            boolean supported = false;
            if (entry != null) {
                if (java.nio.file.Files.isDirectory(entry)) {
                    supported = java.nio.file.Files.isDirectory(entry.resolve("shaders/world_unbound_space"));
                } else if (java.nio.file.Files.isRegularFile(entry) && packName.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) {
                    try (var zip = new java.util.zip.ZipFile(entry.toFile())) {
                        var entries = zip.entries();
                        while (entries.hasMoreElements()) {
                            String name = entries.nextElement().getName();
                            if (name.contains("world_unbound_space/") || name.contains("world_unbound_space\\")) {
                                supported = true;
                                break;
                            }
                        }
                    }
                }
            }
            cachedPackName = packName;
            cachedPackMtime = mtime;
            cachedMegaShaderSupported = supported;
            return supported;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void notifyIfUnsupportedShader(ClientLevel level) {
        if (level == null) return;
        if (level.dimension() != OrbitalZones.DIMENSION
                && level.dimension() != dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION) return;
        if (!dev.modmind.unbound_mega.client.render.ShaderPass.PACK.getAsBoolean()) return;
        if (activeShaderSupportsMegaSpace()) return;
        if (cachedPackName != null && !cachedPackName.isBlank() && !cachedPackName.equals(warnedUnsupportedPack)) {
            warnedUnsupportedPack = cachedPackName;
            var player = Minecraft.getInstance().player;
            if (player != null) {
                player.displayClientMessage(Component.literal(
                        "§e[无垠巨构] §f当前光影 §b" + cachedPackName
                                + " §f未适配深空宇宙，已在巨构维度自动启用防残影保护（切换至 §aComplementaryUnbound / Photon / Bliss-Voxy / Solas §f可享完整巨构光影）"),
                        false);
            }
        }
    }

    public static boolean isPlainPipeline(ClientLevel level) {
        if (level == null) return false;
        if (!plainLookupDone) {
            plainLookupDone = true;
            try {
                var cls = Class.forName("me.moltea.unbound.client.RenderCompat");
                plainCheck = cls.getMethod("plain", ClientLevel.class);
                plainSkiesField = cls.getField("plainSkies");
            } catch (ReflectiveOperationException | LinkageError ignored) {
                plainCheck = null;
                plainSkiesField = null;
            }
        }
        if (level.dimension() == OrbitalZones.DIMENSION
                || level.dimension() == dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION) {
            if (activeShaderSupportsMegaSpace()) {
                return false;
            }
            if (plainSkiesField != null) {
                try {
                    return plainSkiesField.getBoolean(null);
                } catch (IllegalAccessException ignored) {}
            }
            return true;
        }
        if (plainCheck != null) {
            try {
                return Boolean.TRUE.equals(plainCheck.invoke(null, level));
            } catch (ReflectiveOperationException | LinkageError ignored) {
                return false;
            }
        }
        return false;
    }

    public static ResourceKey<Level> activeSpace(ClientLevel level) {
        return level == null ? null : me.moltea.unbound.client.space.SpaceEye.space(level);
    }

    public static Vec3 eyePosition() {
        return me.moltea.unbound.client.space.SpaceEye.position();
    }

    public static org.joml.Matrix4f orientFrame(org.joml.Matrix4f base) {
        return me.moltea.unbound.client.space.SpaceEye.orient(base);
    }

    public static Vec3 eye() {
        var game=Minecraft.getInstance();
        if(game.level==null) return null;
        if(game.level.dimension()==dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION) {
            // Stand on the habitable 1-AU Ringworld inner surface 11200 units from the Sun (0,0,0) so Sun + Dyson Shell
            // hover at a majestic astronomical scale overhead instead of crowding the zenith!
            return new Vec3(0.0, -11200.0, 0.0);
        }
        var q=rotation();
        if(q==null) return null;
        var t=TravelNetwork.view;
        var rawOffset=game.gameRenderer.getMainCamera().getPosition()
                .subtract(OrbitalZones.origin(t.getInt("slot")).getCenter());
        // Dampen & clamp local station motion so descending 180 blocks on the elevator never plunges into the planet atmosphere/crust!
        double len=rawOffset.length();
        Vec3 clamped=len>1e-4 ? rawOffset.scale(Math.min(18.0, len*0.14)/len) : Vec3.ZERO;
        var station=vector(t,"station");
        var body=vector(t,"body");
        var result=station.add(new Vec3(q.conjugate().transform(clamped.toVector3f())));
        double minClearance=Math.max(48.0, t.getDouble("bodyRadius")+52.0);
        var fromBody=result.subtract(body);
        double dist=fromBody.length();
        if(dist>1e-4 && dist<minClearance) {
            result=body.add(fromBody.scale(minClearance/dist));
        }
        return result;
    }
}
