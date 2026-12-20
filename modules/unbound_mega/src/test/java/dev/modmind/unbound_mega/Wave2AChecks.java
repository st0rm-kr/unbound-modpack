package dev.modmind.unbound_mega;

import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.state.*;
import dev.modmind.unbound_mega.core.type.PlanetYields;
import dev.modmind.unbound_mega.machine.*;
import dev.modmind.unbound_mega.machine.GlobalLogisticsNetwork.Pad;
import dev.modmind.unbound_mega_api.compat.TargetKind;
import dev.modmind.unbound_mega_api.definition.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

final class Wave2AChecks {
    private static void require(boolean valid,String message) { if (!valid) throw new AssertionError(message); }
    private static ResourceLocation mega(String path) { return ResourceLocation.parse("unbound_mega:"+path); }
    private static CommissionedProject project(int slot,OrbitRole role,String type) {
        return new CommissionedProject(mega("test"+slot),ResourceLocation.parse("addon:body"),ResourceLocation.parse("addon:system"),
                TargetKind.EXOPLANET,role,mega(type),slot,new UUID(1,2),42);
    }
    static void definition(List<MegastructureDef> bases) {
        var project = project(19,OrbitRole.MID_ORBIT,"orbital_hub");
        var def = dev.modmind.unbound_mega.core.Projects.synthesize(bases,project,null);
        require(def.zone().slotIndex()==19 && def.hostBody().equals(project.targetId()) && def.spaceAnchor().spaceDimension().equals(project.systemId()),"dynamic geometry");
        require(def.stages().size()==2 && def.stages().getFirst().structure().equals(mega("hub/deck")),"dynamic enclosed stages");
        require(dev.modmind.unbound_mega.core.Projects.synthesize(bases,project(20,OrbitRole.POLAR_FORGE,"orbital_hub"),null)==null,"invalid prototype");
        require(def.tier()==2 && def.stages().getFirst().requirements().getFirst().count()==3000,"remote hub costs");
        for(boolean drill : new boolean[]{true,false}) {
            var costs=dev.modmind.unbound_mega.core.Projects.domainCosts(drill);
            require(costs.size()==2 && costs.stream().allMatch(row->row.size()==4),"domain stages");
            require(costs.getFirst().stream().mapToLong(MaterialRequirement::count).sum()==(drill?8352:9596)
                    && costs.getLast().stream().mapToLong(MaterialRequirement::count).sum()==(drill?7060:5624),"domain totals");
        }
        System.out.println("WAVE_2A_DEFINITION_OK dynamic hub slot 19 and invalid orbit rejection");
    }
    static void run() {
        var state = new GlobalMegaState();
        var earth = ResourceLocation.parse("unbound:earth");
        require(state.discoveredTargets().contains(earth),"Earth seed");
        var first = project(7,OrbitRole.LOW_ORBIT,"orbital_hub");
        state.discover(first.targetId());
        require(state.commission(first),"dynamic commission");
        require(!state.commission(project(8,OrbitRole.MID_ORBIT,"orbital_hub")),"duplicate type");
        require(!state.commission(project(8,OrbitRole.LOW_ORBIT,"orbital_harvester")),"duplicate role");
        require(state.commission(project(8,OrbitRole.MID_ORBIT,"orbital_harvester")),"second role");
        state.focus(first.id());
        state.toggleFocus(first.id());
        require(state.focusedProject()==null,"clear server focus");
        state.toggleFocus(first.id());
        require(first.id().equals(state.focusedProject()),"restore server focus");
        var restored = GlobalMegaState.load(state.save(new CompoundTag(),null),null);
        require(restored.projects().contains(first) && restored.discoveredTargets().contains(first.targetId()) && first.id().equals(restored.focusedProject()),"save reload");
        require(OrbitalZones.nextSlot(Set.of(7,8,10))==9 && OrbitalZones.origin(9).getX()-OrbitalZones.origin(8).getX()==4096,"zone stride");
        require(!BlueprintCompliance.isAllowed(TargetKind.STAR,OrbitRole.POLAR_FORGE,mega("dyson_ring")),"stellar rejection");
        require(!BlueprintCompliance.isAllowed(TargetKind.MOON,OrbitRole.RIFT_SIPHON,mega("wormhole_tap")),"moon rejection");
        require(BlueprintCompliance.isAllowed(TargetKind.VENT_DOMAIN,OrbitRole.MANTLE_PIERCE,mega("mantle_drill")),"drill");
        require(BlueprintCompliance.isAllowed(TargetKind.RIFT_DOMAIN,OrbitRole.RIFT_SIPHON,mega("wormhole_tap")),"tap");
        require(PlanetYields.pool(earth).size()==10 && PlanetYields.pool(earth).equals(PlanetYields.pool(ResourceLocation.parse("minecraft:overworld"))),"earth pool");
        require(PlanetYields.pool(mega("nether_depths")).size()==14 && PlanetYields.pool(mega("end_rift")).size()==14,"domains");
        require(PlanetYields.pool(first.targetId()).size()==6 && PlanetYields.pool(ResourceLocation.parse("unbound:thalassia")).size()==14,"exoplanets");
        require(PlanetYields.burst(1,0)==256 && PlanetYields.burst(2,500000)==404 && PlanetYields.burst(3,Integer.MAX_VALUE)==1024,"burst bounds");
        var network = new GlobalLogisticsNetwork();
        for (int index=0;index<3;index++) network.put(new Pad(new BlockPos(index*100000,80,0),LogisticsMode.DEMAND,"alpha"));
        network.put(new Pad(BlockPos.ZERO,LogisticsMode.SUPPLY,"alpha"));
        network.put(new Pad(BlockPos.ZERO.above(),LogisticsMode.DEMAND,"beta"));
        var saved = GlobalLogisticsNetwork.load(network.save(new CompoundTag(),null),null);
        var visited = new ArrayList<Integer>();
        int cursor = 0;
        for (int trip=0;trip<4;trip++) cursor = saved.route("alpha",cursor,pad -> pad.pos().getX()!=0 && visited.add(pad.pos().getX())).next();
        require(visited.equals(List.of(100000,200000,100000,200000)),"skip full and rotate");
        require(new GlobalLogisticsNetwork().route("alpha",0,pad -> true).sent()==0,"separate dimension");
        require(ForgeProcess.RECIPES.size()==9 && ForgeProcess.RECIPES.stream().map(ForgeProcess.Recipe::result).distinct().count()==9,"forge recipes");
        var cells = new HashSet<BlockPos>();
        Footprint.visit(BlockPos.ZERO,Machines.Role.MANTLE_DRILL_ANCHOR,cells::add);
        require(cells.size()==489,"7x7x10 anchor");
        System.out.println("WAVE_2A_OK commissioning, persistence, blueprint compliance, pools, bursts, channels, forge and anchors");
    }
}
