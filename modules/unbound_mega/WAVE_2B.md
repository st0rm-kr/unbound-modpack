# Wave 2B — unbound_mega / 1.21.1 NeoForge

[Module JAR](build/libs/unbound_mega-0.1.0.jar) — SHA-256: 0F807DEE83BDDFB76E7740D421FC6A048E5D8EAC53013E68D9C0A21EE0D3CB8F

Managed build (test depends on phaseZeroTest). All changed main classes and resources checked against the resulting JAR. No imports of me.moltea.unbound outside compat.unbound. Existing PhaseZero and PhaseThree glass expectations updated to the new clear floor contract.

> Task :phaseZeroTest

Wave 2B OK: 20 clear palettes, 27 forge well cells, 11 parts, cabin wiring and 120 FPS math, all footprints

Part B: docking ledger, anchor boundary and lift state passed

Phase 2: fallback, sails, nodes, telemetry, sky gate and six-face FE budget passed

BUILD SUCCESSFUL in 11s

## Pack acceptance (not run)

- Test freshly commissioned structures and previously built stations separately; templates do not retrofit existing blocks. Compare Iris/Complementary on and off including glass occlusion, sky depth and shadow passes. A fixed 0.998 depth cap can occlude distant geometry depending on projection; it cannot guarantee 80-block visibility.
- Run forge to completion, watch four 40-tick arrivals, drop launch and impact, near and distant logistics, both active anchors and night/End sky. Check sight lines from above and below.
- Board both directions in multiplayer, cancel, reconnect and verify original camera, passenger positions and destination. Test held items on replaceable and blocked cells at chunk boundaries.

## Files written or regenerated (plus this report)

- [src/main/java/dev/modmind/unbound_mega/client/render/ElevatorCabinEntityRenderer.java](src/main/java/dev/modmind/unbound_mega/client/render/ElevatorCabinEntityRenderer.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/MachineRenderer.java](src/main/java/dev/modmind/unbound_mega/client/render/MachineRenderer.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/OrbitalClient.java](src/main/java/dev/modmind/unbound_mega/client/render/OrbitalClient.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/OrbitalSkyEffects.java](src/main/java/dev/modmind/unbound_mega/client/render/OrbitalSkyEffects.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/PlacementPreviewRenderer.java](src/main/java/dev/modmind/unbound_mega/client/render/PlacementPreviewRenderer.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/PlanetAtlas.java](src/main/java/dev/modmind/unbound_mega/client/render/PlanetAtlas.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/ShuttleFlightManager.java](src/main/java/dev/modmind/unbound_mega/client/render/ShuttleFlightManager.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/Spectacle.java](src/main/java/dev/modmind/unbound_mega/client/render/Spectacle.java)
- [src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZoneBuilder.java](src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZoneBuilder.java)
- [src/main/java/dev/modmind/unbound_mega/core/travel/LiftRide.java](src/main/java/dev/modmind/unbound_mega/core/travel/LiftRide.java)
- [src/main/java/dev/modmind/unbound_mega/core/travel/TravelNetwork.java](src/main/java/dev/modmind/unbound_mega/core/travel/TravelNetwork.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Anchors.java](src/main/java/dev/modmind/unbound_mega/machine/Anchors.java)
- [src/main/java/dev/modmind/unbound_mega/machine/CosmosNetwork.java](src/main/java/dev/modmind/unbound_mega/machine/CosmosNetwork.java)
- [src/main/java/dev/modmind/unbound_mega/machine/ElevatorCabinEntity.java](src/main/java/dev/modmind/unbound_mega/machine/ElevatorCabinEntity.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Footprint.java](src/main/java/dev/modmind/unbound_mega/machine/Footprint.java)
- [src/main/java/dev/modmind/unbound_mega/machine/LiftSafety.java](src/main/java/dev/modmind/unbound_mega/machine/LiftSafety.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Logistics.java](src/main/java/dev/modmind/unbound_mega/machine/Logistics.java)
- [src/main/java/dev/modmind/unbound_mega/machine/MachineBlock.java](src/main/java/dev/modmind/unbound_mega/machine/MachineBlock.java)
- [src/main/java/dev/modmind/unbound_mega/machine/MachineEntity.java](src/main/java/dev/modmind/unbound_mega/machine/MachineEntity.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Machines.java](src/main/java/dev/modmind/unbound_mega/machine/Machines.java)
- [src/main/java/dev/modmind/unbound_mega/machine/PortBuffers.java](src/main/java/dev/modmind/unbound_mega/machine/PortBuffers.java)
- [src/main/resources/assets/unbound_mega/models/block/cargo_shuttle.json](src/main/resources/assets/unbound_mega/models/block/cargo_shuttle.json)
- [src/main/resources/assets/unbound_mega/models/block/command_table.json](src/main/resources/assets/unbound_mega/models/block/command_table.json)
- [src/main/resources/assets/unbound_mega/models/block/drill_collar.json](src/main/resources/assets/unbound_mega/models/block/drill_collar.json)
- [src/main/resources/assets/unbound_mega/models/block/drop_pod.json](src/main/resources/assets/unbound_mega/models/block/drop_pod.json)
- [src/main/resources/assets/unbound_mega/models/block/landing_deck.json](src/main/resources/assets/unbound_mega/models/block/landing_deck.json)
- [src/main/resources/assets/unbound_mega/models/block/launch_gantry.json](src/main/resources/assets/unbound_mega/models/block/launch_gantry.json)
- [src/main/resources/assets/unbound_mega/models/block/logistics_deck.json](src/main/resources/assets/unbound_mega/models/block/logistics_deck.json)
- [src/main/resources/assets/unbound_mega/models/block/mining_shuttle.json](src/main/resources/assets/unbound_mega/models/block/mining_shuttle.json)
- [src/main/resources/assets/unbound_mega/models/block/piercer.json](src/main/resources/assets/unbound_mega/models/block/piercer.json)
- [src/main/resources/assets/unbound_mega/models/block/rift_pylon.json](src/main/resources/assets/unbound_mega/models/block/rift_pylon.json)
- [src/main/resources/assets/unbound_mega/models/block/terminal_dock.json](src/main/resources/assets/unbound_mega/models/block/terminal_dock.json)
- [src/main/resources/data/unbound_mega/structure/drill/shaft.nbt](src/main/resources/data/unbound_mega/structure/drill/shaft.nbt)
- [src/main/resources/data/unbound_mega/structure/drill/well.nbt](src/main/resources/data/unbound_mega/structure/drill/well.nbt)
- [src/main/resources/data/unbound_mega/structure/forge/chamber.nbt](src/main/resources/data/unbound_mega/structure/forge/chamber.nbt)
- [src/main/resources/data/unbound_mega/structure/forge/constraint.nbt](src/main/resources/data/unbound_mega/structure/forge/constraint.nbt)
- [src/main/resources/data/unbound_mega/structure/forge/sanctum.nbt](src/main/resources/data/unbound_mega/structure/forge/sanctum.nbt)
- [src/main/resources/data/unbound_mega/structure/hub/canopy.nbt](src/main/resources/data/unbound_mega/structure/hub/canopy.nbt)
- [src/main/resources/data/unbound_mega/structure/hub/deck.nbt](src/main/resources/data/unbound_mega/structure/hub/deck.nbt)
- [src/main/resources/data/unbound_mega/structure/jupiter/ring.nbt](src/main/resources/data/unbound_mega/structure/jupiter/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/jupiter/well.nbt](src/main/resources/data/unbound_mega/structure/jupiter/well.nbt)
- [src/main/resources/data/unbound_mega/structure/mars/ring.nbt](src/main/resources/data/unbound_mega/structure/mars/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/mars/well.nbt](src/main/resources/data/unbound_mega/structure/mars/well.nbt)
- [src/main/resources/data/unbound_mega/structure/mercury/ring.nbt](src/main/resources/data/unbound_mega/structure/mercury/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/mercury/well.nbt](src/main/resources/data/unbound_mega/structure/mercury/well.nbt)
- [src/main/resources/data/unbound_mega/structure/moon/ring.nbt](src/main/resources/data/unbound_mega/structure/moon/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/moon/well.nbt](src/main/resources/data/unbound_mega/structure/moon/well.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/dome.nbt](src/main/resources/data/unbound_mega/structure/sun/dome.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/frame.nbt](src/main/resources/data/unbound_mega/structure/sun/frame.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/ring.nbt](src/main/resources/data/unbound_mega/structure/sun/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/wormhole/ring.nbt](src/main/resources/data/unbound_mega/structure/wormhole/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/wormhole/tap.nbt](src/main/resources/data/unbound_mega/structure/wormhole/tap.nbt)
- [src/test/java/dev/modmind/unbound_mega/PhaseThreeChecks.java](src/test/java/dev/modmind/unbound_mega/PhaseThreeChecks.java)
- [src/test/java/dev/modmind/unbound_mega/PhaseZeroChecks.java](src/test/java/dev/modmind/unbound_mega/PhaseZeroChecks.java)
- [src/test/java/dev/modmind/unbound_mega/Wave2BChecks.java](src/test/java/dev/modmind/unbound_mega/Wave2BChecks.java)
- [tools/BuildFleet.ps1](tools/BuildFleet.ps1)
- [tools/BuildStations.ps1](tools/BuildStations.ps1)
