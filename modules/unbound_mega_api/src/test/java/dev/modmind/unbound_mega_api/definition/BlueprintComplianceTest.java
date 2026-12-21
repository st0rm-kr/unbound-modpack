package dev.modmind.unbound_mega_api.definition;

import static dev.modmind.unbound_mega_api.compat.TargetKind.*;
import static dev.modmind.unbound_mega_api.definition.OrbitRole.*;
import static org.junit.jupiter.api.Assertions.*;

import dev.modmind.unbound_mega_api.compat.NoopUnboundPort;
import dev.modmind.unbound_mega_api.compat.TargetKind;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class BlueprintComplianceTest {
    private static final Set<String> ORBITAL = Set.of("orbital_hub", "orbital_harvester");
    private static final Map<OrbitRole, Set<String>> PLANETARY = Map.of(LOW_ORBIT, ORBITAL, MID_ORBIT, ORBITAL);
    private static final Map<TargetKind, Map<OrbitRole, Set<String>>> EXPECTED = Map.of(
            STAR, Map.of(
                    EQUATORIAL_DYSON, Set.of("dyson_ring"),
                    POLAR_FORGE, Set.of("stellar_forge"),
                    HABITABLE_RING, Set.of("ringworld")),
            PLANET, PLANETARY, MOON, PLANETARY, GAS_GIANT, PLANETARY, EXOPLANET, PLANETARY,
            VENT_DOMAIN, Map.of(MANTLE_PIERCE, Set.of("mantle_drill")),
            RIFT_DOMAIN, Map.of(RIFT_SIPHON, Set.of("wormhole_tap")));

    @Test
    void everyTargetOrbitAndBlueprint() {
        var paths = List.of("dyson_ring", "stellar_forge", "ringworld", "orbital_hub", "orbital_harvester",
                "mantle_drill", "wormhole_tap", "unknown", "dyson_control_hub", "mantle_pierce_drill");
        for (var kind : TargetKind.values()) {
            for (var role : OrbitRole.values()) {
                var allowed = EXPECTED.get(kind).getOrDefault(role, Set.of());
                for (var path : paths) {
                    var id = ResourceLocation.fromNamespaceAndPath("unbound_mega", path);
                    assertEquals(allowed.contains(path), BlueprintCompliance.isAllowed(kind, role, id),
                            () -> kind + " / " + role + " / " + id);
                    var foreign = ResourceLocation.fromNamespaceAndPath("other", path);
                    assertFalse(BlueprintCompliance.isAllowed(kind, role, foreign),
                            () -> kind + " / " + role + " / " + foreign);
                }
            }
        }
    }

    @Test
    void orbitListsAreExactAndImmutable() {
        for (var kind : TargetKind.values()) {
            var roles = BlueprintCompliance.allowedOrbits(kind);
            assertEquals(EXPECTED.get(kind).keySet().stream().sorted().toList(), roles);
            assertThrows(UnsupportedOperationException.class, roles::clear);
        }
    }

    @Test
    void missingInputsAreDenied() {
        var ring = ResourceLocation.parse("unbound_mega:dyson_ring");
        assertFalse(BlueprintCompliance.isAllowed(null, EQUATORIAL_DYSON, ring));
        assertFalse(BlueprintCompliance.isAllowed(STAR, null, ring));
        assertFalse(BlueprintCompliance.isAllowed(STAR, EQUATORIAL_DYSON, null));
    }

    @Test
    void legacyPortInheritsDiscoveryDefaults() {
        var port = new NoopUnboundPort();
        assertEquals(List.of(), port.listStarSystems());
        assertEquals(List.of(), port.listAllTargets());
        assertFalse(port.isTargetDiscovered(null, ResourceLocation.parse("unbound:earth")));
        port.onAnyPlayerTargetDiscovered((player, id) -> fail("Unexpected discovery"));
    }
}
