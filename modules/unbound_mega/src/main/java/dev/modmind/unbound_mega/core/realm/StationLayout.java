package dev.modmind.unbound_mega.core.realm;

import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * Authoritative hard-sci-fi megastructure station layout anchored relative to OrbitalZones.center(def).
 * All coordinates are verified against the bundled NBT templates in data/unbound_mega/structure/stations/.
 */
public record StationLayout(
        ResourceLocation template,
        BlockPos cornerOffset,
        BlockPos arrivalOffset,
        float arrivalYaw,
        BlockPos berthOffset,
        int berthRadius,
        BlockPos elevatorTerminalOffset,
        BlockPos dropSenderOffset,
        BlockPos harvesterCoreOffset,
        BlockPos stellarForgeCoreOffset,
        int pressurizedRadius,
        boolean hasDrillShaft,
        int drillTopOffsetY,
        boolean mantleDrill,
        boolean hasWormholeRing,
        BlockPos ringCenterOffset,
        float ringInnerRadius
) {
    private static ResourceLocation station(String name) {
        return ResourceLocation.fromNamespaceAndPath("unbound_mega", "stations/" + name);
    }

    // 0. 方案A · 双环苍穹星港 (161x73x125, 1F Quantum Elevator @(80,17,50), empty berth @(80,30,113))
    public static final StationLayout ORBITAL_HUB = new StationLayout(
            station("twin_ring_orbital_starport"),
            new BlockPos(-80, -17, -50),
            new BlockPos(0, 1, 3), 180f,
            new BlockPos(0, 13, 63), 24,
            new BlockPos(0, 1, -3),
            new BlockPos(3, 1, 0),
            null,
            null,
            115,
            false, 0, false,
            false, BlockPos.ZERO, 0f
    );

    // 1. 巨构1 · 戴森球高能聚能塔站 (177x99x177, 1F Quantum Elevator @(88,26,88), empty berth @(61,27,133))
    public static final StationLayout DYSON_RING = new StationLayout(
            station("dyson_solar_collector_tower"),
            new BlockPos(-88, -26, -88),
            new BlockPos(0, 1, 4), 180f,
            new BlockPos(-27, 1, 45), 24,
            null,
            null,
            null,
            null,
            122,
            false, 0, false,
            false, BlockPos.ZERO, 0f
    );

    // 2. 巨构2 · 虫洞裂隙加速钻井站 (169x107x84, Ring @(84,60,17) r=20, 9x9 hollow bore axis (84,0..42,17), empty berth @(84,52,54))
    public static final StationLayout WORMHOLE_TAP = new StationLayout(
            station("subspace_ring_rift_tap"),
            new BlockPos(-84, -36, -17),
            new BlockPos(0, 16, 20), 180f,
            new BlockPos(0, 16, 37), 24,
            new BlockPos(-11, 16, 18),
            new BlockPos(11, 16, 18),
            new BlockPos(11, 16, 24),
            null,
            118,
            true, 1, false,
            true, new BlockPos(0, 24, 0), 20.0f
    );

    // 3. 巨构3 · 垂直尖锐型恒星汲能熔炉塔 (126x170x49, 1F Quantum Elevator @(55,67,30), empty berth @(109,61,25))
    public static final StationLayout STELLAR_FORGE = new StationLayout(
            station("stellar_forge_citadel"),
            new BlockPos(-55, -67, -30),
            new BlockPos(0, 1, 4), 180f,
            new BlockPos(54, -6, -5), 22,
            null,
            null,
            null,
            new BlockPos(0, 1, -4),
            122,
            false, 0, false,
            false, BlockPos.ZERO, 0f
    );

    // 4. 巨构4 · 炽红系多层地幔深钻站 (159x106x125, 9x9 hollow bore axis (79,0..36,62), empty berth @(79,36,97))
    public static final StationLayout MANTLE_DRILL = new StationLayout(
            station("mantle_drill_station"),
            new BlockPos(-79, -34, -62),
            new BlockPos(0, 2, 20), 180f,
            new BlockPos(0, 2, 35), 24,
            new BlockPos(-11, 2, 22),
            new BlockPos(11, 2, 22),
            new BlockPos(11, 2, 28),
            null,
            118,
            true, 2, true,
            false, BlockPos.ZERO, 0f
    );

    // 5. 巨构5 · 模块化轨道采集精炼港 (199x61x133, 1F Quantum Elevator @(94,8,64), dual empty berths @(175,9,84))
    public static final StationLayout ORBITAL_HARVESTER = new StationLayout(
            station("orbital_refinery_hub"),
            new BlockPos(-94, -8, -64),
            new BlockPos(0, 1, 3), 180f,
            new BlockPos(81, 1, 20), 40,
            new BlockPos(0, 1, -4),
            new BlockPos(66, 1, -12),
            new BlockPos(66, 1, -6),
            null,
            134,
            false, 0, false,
            false, BlockPos.ZERO, 0f
    );

    public static StationLayout forDef(MegastructureDef def) {
        return def == null ? ORBITAL_HUB : forType(def.type().getPath());
    }

    public static StationLayout forType(String typePath) {
        if (typePath == null) return ORBITAL_HUB;
        return switch (typePath) {
            case "dyson_ring" -> DYSON_RING;
            case "wormhole_tap" -> WORMHOLE_TAP;
            case "stellar_forge" -> STELLAR_FORGE;
            case "mantle_drill" -> MANTLE_DRILL;
            case "orbital_harvester" -> ORBITAL_HARVESTER;
            default -> ORBITAL_HUB;
        };
    }

    public BlockPos cornerPos(BlockPos center) { return center.offset(cornerOffset); }
    public BlockPos arrivalPos(BlockPos center) { return center.offset(arrivalOffset); }
    public BlockPos berthPos(BlockPos center) { return center.offset(berthOffset); }
    public BlockPos elevatorTerminalPos(BlockPos center) { return elevatorTerminalOffset == null ? null : center.offset(elevatorTerminalOffset); }
    public BlockPos dropSenderPos(BlockPos center) { return dropSenderOffset == null ? null : center.offset(dropSenderOffset); }
    public BlockPos harvesterCorePos(BlockPos center) { return harvesterCoreOffset == null ? null : center.offset(harvesterCoreOffset); }
    public BlockPos stellarForgeCorePos(BlockPos center) { return stellarForgeCoreOffset == null ? null : center.offset(stellarForgeCoreOffset); }
    public BlockPos ringCenterPos(BlockPos center) { return center.offset(ringCenterOffset); }
}
