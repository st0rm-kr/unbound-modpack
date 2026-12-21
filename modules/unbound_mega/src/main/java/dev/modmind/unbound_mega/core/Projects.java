package dev.modmind.unbound_mega.core;

import dev.modmind.unbound_mega.core.state.CommissionedProject;
import dev.modmind.unbound_mega.core.type.PlanetYields;
import dev.modmind.unbound_mega_api.compat.*;
import dev.modmind.unbound_mega_api.definition.*;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

public final class Projects {
    private static MaterialRequirement material(String id, int count) {
        return new MaterialRequirement(ResourceLocation.parse(id), count);
    }

    public static List<List<MaterialRequirement>> domainCosts(boolean drill) {
        return drill ? List.of(
            List.of(material("unbound:rocket_hull", 4000),
                    material("create:sturdy_sheet", 2048),
                    material("powah:crystal_blazing", 2048),
                    material("fluxnetworks:flux_block", 256)),
            List.of(material("unbound:observatory_plating", 3000),
                    material("create:precision_mechanism", 1500),
                    material("powah:crystal_niotic", 2048),
                    material("unbound:station_lamp", 512))) : List.of(
            List.of(material("unbound:observatory_plating", 4000),
                    material("ae2:fluix_block", 1500),
                    material("ae2:engineering_processor", 2048),
                    material("fluxnetworks:flux_core", 2048)),
            List.of(material("unbound:glassplast", 3000),
                    material("powah:crystal_spirited", 2048),
                    material("ae2:quantum_ring", 64),
                    material("unbound:astral_lamp", 512)));
    }

    public static List<List<MaterialRequirement>> ringworldCosts() {
        return List.of(
            List.of(material("unbound:observatory_plating", 8000),
                    material("dysoncubeproject:beam", 4096),
                    material("create:precision_mechanism", 2500),
                    material("powah:crystal_niotic", 3000)),
            List.of(material("unbound:rocket_hull", 10000),
                    material("dysoncubeproject:solar_sail", 6144),
                    material("ae2:engineering_processor", 4000),
                    material("powah:crystal_spirited", 3500)),
            List.of(material("unbound:glassplast", 10000),
                    material("ae2:quantum_ring", 128),
                    material("powah:crystal_nitro", 3000),
                    material("fluxnetworks:flux_block", 1536)));
    }

    public static MegastructureDef synthesize(List<MegastructureDef> bases, CommissionedProject project, CelestialTarget target) {
        if (!BlueprintCompliance.isAllowed(project.targetKind(),project.orbitRole(),project.blueprintType())) return null;
        String path = project.blueprintType().getPath();
        boolean drill = path.equals("mantle_drill"), tap = path.equals("wormhole_tap"), ringworld = path.equals("ringworld");
        var prototype = bases.stream().filter(def -> def.id().equals(project.id())).findFirst().orElseGet(() ->
                bases.stream().filter(def -> drill || tap ? def.id().getPath().equals("moon_harvester")
                        : ringworld ? def.id().getPath().equals("sun_dyson_ring")
                        : def.type().equals(project.blueprintType())).findFirst().orElse(null));
        if (prototype == null) return null;
        var stages = prototype.stages();
        boolean remoteHub = path.equals("orbital_hub") && !prototype.id().equals(project.id());
        if (remoteHub) {
            var tierTwo = bases.stream().filter(d -> d.id().getPath().equals("moon_harvester")).findFirst().orElse(null);
            if (tierTwo == null) return null;
            stages = stages.stream().map(st -> new StageSpec(st.stage(),st.titleKey(),st.structure(),
                    tierTwo.stages().get(st.stage()-1).requirements())).toList();
        }
        if (drill || tap) {
            var costs = domainCosts(drill);
            var templates = drill ? List.of("drill/shaft","drill/well") : List.of("wormhole/ring","wormhole/tap");
            stages = java.util.stream.IntStream.range(0,2).mapToObj(index -> {
                var stage = prototype.stages().get(index);
                return new StageSpec(stage.stage(),stage.titleKey(), ResourceLocation.parse("unbound_mega:"+templates.get(index)), costs.get(index));
            }).toList();
        }
        if (ringworld) {
            var costs = ringworldCosts();
            stages = java.util.stream.IntStream.range(0, 3).mapToObj(index -> {
                var stage = prototype.stages().get(index);
                return new StageSpec(stage.stage(), "mega.unbound_mega.ringworld.stage" + (index + 1), stage.structure(), costs.get(index));
            }).toList();
        }
        var behavior = prototype.behaviorConfig();
        if (drill || tap || path.equals("orbital_harvester")) behavior = new BehaviorConfig(behavior.energyPerCycle(),20,PlanetYields.resolve(project.targetId()));
        var zone = prototype.zone();
        var anchor = prototype.spaceAnchor();
        var sky = prototype.skybox();
        boolean original = prototype.id().equals(project.id());
        if (!original) {
            zone = new OrbitalZone(project.zoneIndex(),zone.gravity(),zone.pressurizedRadius(),zone.buildableBoxes());
            if (ringworld) {
                anchor = new SpaceAnchor(project.systemId(),
                        dev.modmind.unbound_mega.compat.unbound.MegaAddon.RINGWORLD_ORBIT_RADIUS,
                        0.0,
                        dev.modmind.unbound_mega.compat.unbound.MegaAddon.RINGWORLD_BODY_RADIUS + 60.0);
            } else {
                double distance = target == null ? anchor.orbitRadius() : target.orbitRadius();
                anchor = new SpaceAnchor(project.systemId(),distance + (project.orbitRole()==OrbitRole.MID_ORBIT ? 48 : 0),anchor.orbitSpeed(),anchor.dockRadius());
            }
            var texture = target == null ? null : ResourceLocation.tryParse(target.textureHint());
            sky = new SkyboxProfile(project.targetId(),texture == null ? sky.planetTexture() : texture,
                    sky.planetScale(),sky.rotationSpeed(),sky.hasExtractionBeam(),sky.beamColor());
        }
        ResourceLocation hostDim = ringworld
                ? dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION.location()
                : (original || target == null ? prototype.hostDimension() : target.hostDimension().orElse(prototype.hostDimension()));
        return new MegastructureDef(project.id(),project.blueprintType(),remoteHub ? 2 : prototype.tier(),prototype.category(),project.targetId(),
                hostDim,
                anchor,prototype.unlock(),zone,sky,stages,behavior,prototype.journal());
    }
}
