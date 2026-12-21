package dev.modmind.unbound_mega_api.definition;

import dev.modmind.unbound_mega_api.compat.TargetKind;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/** Checks blueprint eligibility. The commissioning service must separately check occupancy. */
public final class BlueprintCompliance {
    private BlueprintCompliance() {}

    public static List<OrbitRole> allowedOrbits(TargetKind targetKind) {
        return switch (targetKind) {
            case STAR -> List.of(OrbitRole.EQUATORIAL_DYSON, OrbitRole.POLAR_FORGE, OrbitRole.HABITABLE_RING);
            case PLANET, MOON, GAS_GIANT, EXOPLANET -> List.of(OrbitRole.LOW_ORBIT, OrbitRole.MID_ORBIT);
            case VENT_DOMAIN -> List.of(OrbitRole.MANTLE_PIERCE);
            case RIFT_DOMAIN -> List.of(OrbitRole.RIFT_SIPHON);
        };
    }

    public static boolean isAllowed(TargetKind targetKind, OrbitRole orbitRole, ResourceLocation blueprintType) {
        if (targetKind == null || orbitRole == null || blueprintType == null
                || !"unbound_mega".equals(blueprintType.getNamespace())
                || !allowedOrbits(targetKind).contains(orbitRole)) {
            return false;
        }
        String path = blueprintType.getPath();
        return switch (orbitRole) {
            case EQUATORIAL_DYSON -> path.equals("dyson_ring");
            case POLAR_FORGE -> path.equals("stellar_forge");
            case HABITABLE_RING -> path.equals("ringworld");
            case LOW_ORBIT, MID_ORBIT -> path.equals("orbital_hub") || path.equals("orbital_harvester");
            case MANTLE_PIERCE -> path.equals("mantle_drill");
            case RIFT_SIPHON -> path.equals("wormhole_tap");
        };
    }
}
