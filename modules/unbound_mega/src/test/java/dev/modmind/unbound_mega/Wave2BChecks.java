package dev.modmind.unbound_mega;

import com.google.gson.JsonParser;
import dev.modmind.unbound_mega.core.travel.LiftRide;
import dev.modmind.unbound_mega.machine.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

final class Wave2BChecks {
    private static void require(boolean pass,String reason) {
        if (!pass) throw new AssertionError(reason);
    }

    static void run() throws Exception {
        var resources=Path.of("src/main/resources");
        var assets=resources.resolve("assets/unbound_mega");
        var source=Path.of("src/main/java/dev/modmind/unbound_mega");
        require(!Files.readString(Path.of("tools/BuildStations.ps1")).contains("ring_glass"),"station generator");
        int count=0;
        try (var paths=Files.walk(resources.resolve("data/unbound_mega/structure"))) {
            for (var path:paths.filter(file -> file.toString().endsWith(".nbt")).toList()) {
                if (path.getParent().getFileName().toString().equals("stations")) continue;
                var root=NbtIo.readCompressed(path,NbtAccounter.create(32000000));
                var palette=root.getList("palette",Tag.TAG_COMPOUND);
                require(!palette.isEmpty() && !root.contains("palettes"),"unverified palette: "+path);
                for (int index=0;index<palette.size();index++) {
                    String id=palette.getCompound(index).getString("Name");
                    require(!id.contains("glass") || Set.of("unbound:glassplast","unbound:astral_glass").contains(id),id+" in "+path);
                }
                if (path.endsWith("forge/constraint.nbt")) {
                    var size=root.getList("size",Tag.TAG_INT);
                    int hx=size.getInt(0)/2, hz=size.getInt(2)/2;
                    var well=new HashSet<BlockPos>();
                    for (var entry:root.getList("blocks",Tag.TAG_COMPOUND)) {
                        var cell=(CompoundTag)entry;
                        var coords=cell.getList("pos",Tag.TAG_INT);
                        if (palette.getCompound(cell.getInt("state")).getString("Name").equals("unbound:astral_glass"))
                            well.add(new BlockPos(coords.getInt(0),coords.getInt(1),coords.getInt(2)));
                    }
                    for (var cell:BlockPos.betweenClosed(hx+4,0,hz+11,hx+6,2,hz+13)) require(well.contains(cell),"forge well "+cell);
                }
                count++;
            }
        }
        require(count>=20,"station templates");
        var parts=List.of("mining_shuttle","cargo_shuttle","drop_pod","piercer","landing_deck","logistics_deck",
                "command_table","drill_collar","rift_pylon","launch_gantry","terminal_dock");
        String registry=Files.readString(source.resolve("client/render/MachineRenderer.java"));
        for (String part:parts) {
            require(registry.contains("\""+part+"\""),"unregistered "+part);
            var json=Files.readString(assets.resolve("models/block/"+part+".json"));
            var model=net.minecraft.client.renderer.block.model.BlockModel.fromString(json);
            var textures=JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures");
            require(model.getElements().size()>=8,part);
            for (var entry:textures.entrySet()) {
                String id=entry.getValue().getAsString();
                require(id.startsWith("unbound_mega:block/") && ImageIO.read(assets.resolve("textures/"+id.split(":")[1]+".png").toFile())!=null,id);
            }
            for (var box:model.getElements()) for (var face:box.faces.values()) require(textures.has(face.texture().substring(1)),part);
        }
        String machines=Files.readString(source.resolve("machine/Machines.java"));
        require(machines.contains("VEHICLES.register(\"elevator_cabin\"") && machines.contains("VEHICLES.register(bus)")
                && machines.contains("ElevatorCabinEntity::new") && Files.readString(source.resolve("client/render/OrbitalClient.java"))
                .contains("registerEntityRenderer(Machines.CABIN.get()"),"cabin registration");
        for (boolean up:new boolean[]{false,true}) {
            for (int tick=0;tick<LiftRide.DURATION;tick++) {
                double start=LiftRide.position(130,tick,up),end=LiftRide.position(130,tick+1,up);
                require(up?end>start:end<start,"ride direction");
                for (int frame=0;frame<6;frame++) {
                    double fraction=frame/6.;
                    require(Math.abs(start+(end-start)*fraction-LiftRide.position(130,tick+fraction,up))<.006,"120 fps interpolation");
                }
            }
            require(LiftRide.position(130,96,up)==130+(up?184:-184),"destination");
        }
        for (var role:Machines.Role.values()) {
            var base=new BlockPos(-16,72,15);
            var cells=new HashSet<BlockPos>();
            Footprint.preview(base,role,cell -> require(cells.add(cell),"duplicate preview"));
            int radius=Footprint.radius(role),height=Footprint.height(role);
            require(cells.size()==(height==1?1:height*(2*radius+1)*(2*radius+1)),role.name());
            for (var cell:cells) require(base.equals(cell)||Footprint.owns(base,cell,role),"preview bounds");
        }
        System.out.println("Wave 2B OK: "+count+" clear palettes, 27 forge well cells, "+parts.size()+" parts, cabin wiring and 120 FPS math, all footprints");
    }
}
