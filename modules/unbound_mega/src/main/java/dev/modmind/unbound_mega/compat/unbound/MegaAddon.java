package dev.modmind.unbound_mega.compat.unbound;

import dev.modmind.unbound_mega.ModMindEntry;
import dev.modmind.unbound_mega.core.data.DefinitionReader;
import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.realm.RingworldZones;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import java.util.LinkedHashSet;
import java.util.Set;
import me.moltea.unbound.api.AddonContext;
import me.moltea.unbound.api.UnboundAddon;
import me.moltea.unbound.api.life.Environment;
import me.moltea.unbound.api.space.Space;
import me.moltea.unbound.api.space.SpaceBodyKind;
import me.moltea.unbound.api.space.SpaceBodySpec;
import me.moltea.unbound.api.travel.Craft;
import me.moltea.unbound.api.travel.DestinationSpec;
import me.moltea.unbound.api.travel.Travel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Unbound's NeoForge scanner instantiates the public UnboundAddon implementation.
 * AddonContext is valid only on the register call stack. Do not retain it for data reloads.
 */
public final class MegaAddon implements UnboundAddon {
    public static final double RINGWORLD_ORBIT_RADIUS = 3200.0;
    public static final Vec3 RINGWORLD_GATEWAY_POS = new Vec3(RINGWORLD_ORBIT_RADIUS, 0.0, 0.0);
    public static final double RINGWORLD_BODY_RADIUS = 160.0;

    public static boolean isRingworldBody(String bodyId, Vec3 center) {
        return bodyId != null && bodyId.contains("ringworld")
                && center != null && center.distanceToSqr(RINGWORLD_GATEWAY_POS) < 25.0;
    }

    private record Place(ResourceKey<Level> dimension, Vec3 center, double radius, float gravity) {}
    private static final Set<Place> PLACES = new LinkedHashSet<>();
    private static boolean registered;

    static synchronized void request(ResourceKey<Level> dimension, Vec3 center, double radius, float gravity) {
        if (dimension == null || center == null || !Double.isFinite(center.x) || !Double.isFinite(center.y)
                || !Double.isFinite(center.z) || !Double.isFinite(radius) || radius <= 0 || !Float.isFinite(gravity) || gravity < 0) {
            throw new IllegalArgumentException("invalid gravity zone");
        }
        Place place = new Place(dimension, center, radius, gravity);
        if (PLACES.contains(place)) return;
        if (registered) throw new IllegalStateException("Unbound gravity registration has closed");
        PLACES.add(place);
    }

    public static java.util.List<String> builtIns() {
        String index = "/data/unbound_mega/gravity-index.txt";
        try (var stream = MegaAddon.class.getResourceAsStream(index)) {
            if (stream == null) throw new IllegalStateException(index);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        } catch (IOException error) {
            throw new IllegalStateException(index, error);
        }
    }

    @Override
    public void register(AddonContext context) {
        synchronized (MegaAddon.class) {
            if (!ModMindEntry.MOD_ID.equals(context.namespace())) throw new IllegalStateException("Unexpected addon namespace");
            if (registered) return;
            var port = new UnboundAdapterImpl();
            var reader = new DefinitionReader(item -> true);
            for (String name : builtIns()) {
                String path = "/data/unbound_mega/unbound_mega/megastructures/" + name + ".json";
                try (var stream = MegaAddon.class.getResourceAsStream(path)) {
                    if (stream == null) throw new IllegalStateException(path);
                    var def = reader.read(ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, name),
                            new InputStreamReader(stream, StandardCharsets.UTF_8));
                    double radius = Math.max(def.zone().pressurizedRadius(),
                            dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def).pressurizedRadius());
                    port.registerGravityZone(OrbitalZones.DIMENSION, Vec3.atCenterOf(OrbitalZones.center(def)),
                            radius, def.zone().gravity());
                } catch (IOException error) {
                    throw new IllegalStateException(path, error);
                }
            }
            for (Place place : PLACES) {
                Environment.addGravityPlace(context, place.dimension(), place.center(), place.radius(), place.gravity());
            }
            var ringworldIcon = ResourceLocation.parse("unbound:textures/gui/sprites/observatory/body/sun.png");
            var ringworldDest = Travel.addDestination(context, new DestinationSpec("ringworld")
                    .dimension(RingworldZones.DIMENSION)
                    .craft(Craft.LUNAR_ROCKET)
                    .fuel(1)
                    .orbit(0.28f)
                    .gravity(1.0f)
                    .name("dimension.unbound_mega.ringworld")
                    .chart(ringworldIcon)
                    .sprite(ringworldIcon));
            Space.addBody(context, new SpaceBodySpec("ringworld")
                    .in(Space.SOLAR_SYSTEM)
                    .kind(SpaceBodyKind.PLANET)
                    .at(RINGWORLD_GATEWAY_POS)
                    .radius(RINGWORLD_BODY_RADIUS)
                    .lands(ringworldDest.id())
                    .name("dimension.unbound_mega.ringworld")
                    .chart(ringworldIcon));
            registered = true;
        }
    }
}
