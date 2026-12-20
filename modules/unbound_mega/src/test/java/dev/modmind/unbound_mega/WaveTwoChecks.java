package dev.modmind.unbound_mega;

import com.google.gson.JsonParser;
import dev.modmind.unbound_mega.core.travel.LiftRide;
import dev.modmind.unbound_mega.machine.Footprint;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import static dev.modmind.unbound_mega.machine.Machines.Role.*;

public final class WaveTwoChecks {
    private static void require(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        var base = new BlockPos(15,72,-16);
        for (var role : List.of(MASS_LAUNCHER, SPACE_ELEVATOR_BASE, STELLAR_RAY_RECEIVER,
                ORBITAL_HARVESTER_CORE, STELLAR_FORGE_CORE)) {
            int h = Footprint.height(role);
            var cells = new HashMap<BlockPos,BlockPos>();
            require(Footprint.visit(base,h,p -> cells.put(p,base)==null),"duplicate");
            require(cells.size()==9*h-1 && !cells.containsKey(base),"volume");
            for (var p : List.copyOf(cells.keySet())) {
                require(Footprint.owns(base,p,h) && !Footprint.visit(base,h,q -> !p.equals(q)),"obstruction");
                var occupied = new HashMap<>(cells);
                var controller = occupied.remove(p);
                require(base.equals(controller),"proxy routing");
                Footprint.dismantle(controller,h,occupied::get,occupied::remove);
                require(occupied.isEmpty(),"teardown from "+p);
            }
            var foreign = base.east();
            cells.put(foreign,base.east(2));
            Footprint.dismantle(base,h,cells::get,cells::remove);
            require(cells.size()==1 && cells.containsKey(foreign),"foreign cell removed");
        }
        for (var face : Direction.values()) {
            require(Footprint.ports(MASS_LAUNCHER,0,face)==(face!=Direction.UP),"launcher "+face);
            require(!Footprint.ports(MASS_LAUNCHER,1,face) && !Footprint.ports(MASS_LAUNCHER,2,face),"barrel");
            require(Footprint.ports(SPACE_ELEVATOR_BASE,0,face)==(face!=Direction.UP)
                    && !Footprint.ports(SPACE_ELEVATOR_BASE,1,face) && !Footprint.ports(SPACE_ELEVATOR_TERMINAL,0,face),"lift face");
        }
        require(!Footprint.ports(MASS_LAUNCHER,0,null),"unsided bypass");
        var ride = new LiftRide();
        double speed = 0;
        for(int i=1;i<=LiftRide.DURATION;i++) {
            double y = LiftRide.height(i,true);
            require(y-LiftRide.height(i-1,true)>speed,"acceleration");
            speed = y-LiftRide.height(i-1,true);
            require(Math.abs(y-LiftRide.height(LiftRide.DURATION-i,false))<1e-7,"descent");
            require(ride.step(true)==(i==LiftRide.DURATION?LiftRide.State.ARRIVED:LiftRide.State.MOVING),"timing");
        }
        require(LiftRide.height(96,true)==184 && LiftRide.height(96,false)==0,"landing");
        require(LiftRide.needsRescue(true,false,false) && LiftRide.needsRescue(true,true,true)
                && !LiftRide.needsRescue(true,true,false) && !LiftRide.needsRescue(false,false,true),"safety");
        int cores = 0;
        var templates = Path.of("src/main/resources/data/unbound_mega/structure");
        try (var tree = Files.walk(templates)) {
            for (var file : tree.filter(p -> p.toString().endsWith(".nbt")).toList()) {
                if (file.getParent().getFileName().toString().equals("stations")) continue;
                var nbt = net.minecraft.nbt.NbtIo.readCompressed(file,net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                var palette = nbt.getList("palette",10);
                var blocks = nbt.getList("blocks",10);
                var size = nbt.getList("size",3);
                int halfX = size.getInt(0)/2, halfZ = size.getInt(2)/2;
                for (int i=0;i<blocks.size();i++) {
                    var block = blocks.getCompound(i);
                    var id = palette.getCompound(block.getInt("state")).getString("Name");
                    if (id.equals("minecraft:structure_void")) continue;
                    var pos = block.getList("pos",3);
                    var cell = new BlockPos(pos.getInt(0)-halfX,pos.getInt(1)-2,pos.getInt(2)-halfZ);
                    var anchor = new BlockPos(5,1,12);
                    if (id.equals("unbound_mega:stellar_forge_core") || id.equals("unbound_mega:orbital_harvester_core")) {
                        require(anchor.equals(cell),"unexpected core "+file);
                        cores++;
                    }
                    require(!Footprint.owns(new BlockPos(-5,1,12),cell,3),"sender obstructed "+file+" "+cell);
                    require(!Footprint.owns(new BlockPos(0,1,-6),cell,4),"terminal obstructed "+file+" "+cell);
                    require(!id.equals("unbound:ring_glass"),"opaque glass "+file);
                    require(!Footprint.owns(anchor,cell,3),"core obstructed "+file+" "+cell+" "+id);
                }
            }
        }
        require(cores==7,"station cores "+cores);
        var root = Path.of("src/main/resources/assets/unbound_mega");
        try (var files = Files.walk(Path.of("src/main/resources"))) {
            var json = files.filter(p -> p.toString().endsWith(".json")).toList();
            for (var path : json) JsonParser.parseString(Files.readString(path));
            System.out.println(json.size()+" resource JSON files parsed");
        }
        for (String locale : List.of("zh_cn","en_us")) {
            var lang = JsonParser.parseString(Files.readString(root.resolve("lang/"+locale+".json"))).getAsJsonObject();
            for (String key : List.of("block.unbound_mega.multiblock_proxy","machine.unbound_mega.space","lift.unbound_mega.blocked"))
                require(lang.has(key),locale+" "+key);
        }
        var parts = List.of("mass_launcher_base",
                "ray_receiver_base",
                "harvester_base",
                "forge_base",
                "elevator_base",
                "mass_launcher_turret",
                "mass_launcher_barrel",
                "mass_launcher_capsule",
                "ray_receiver_cradle",
                "ray_receiver_lens",
                "forge_ring",
                "forge_crystal",
                "harvester_ring",
                "harvester_crystal",
                "elevator_gantry",
                "elevator_pulley",
                "elevator_rail",
                "elevator_weight",
                "elevator_cabin");
        var models = new ArrayList<>(parts);
        models.addAll(List.of("mass_launcher","space_elevator_base","orbital_harvester_core","stellar_forge_core","stellar_ray_receiver"));
        for(var part : models) {
            net.minecraft.client.renderer.block.model.BlockModel.fromString(Files.readString(root.resolve("models/block/"+part+".json")));
            var model = JsonParser.parseString(Files.readString(root.resolve("models/block/"+part+".json"))).getAsJsonObject();
            var textures = model.getAsJsonObject("textures");
            for(var texture : textures.entrySet()) {
                var file = root.resolve("textures/"+texture.getValue().getAsString().split(":")[1]+".png");
                var png = javax.imageio.ImageIO.read(file.toFile());
                require(png.getWidth()==16 && png.getHeight()==16,file.toString());
            }
            require(!model.getAsJsonArray("elements").isEmpty(),part);
            for(var element : model.getAsJsonArray("elements")) {
                var box = element.getAsJsonObject();
                for(int axis=0;axis<3;axis++) {
                    double a = box.getAsJsonArray("from").get(axis).getAsDouble();
                    double b = box.getAsJsonArray("to").get(axis).getAsDouble();
                    require(a>=-16 && b<=32 && a<b,part+" bounds");
                }
                for(var face : box.getAsJsonObject("faces").entrySet())
                    require(textures.has(face.getValue().getAsJsonObject().get("texture").getAsString().substring(1)),part+" texture");
            }
        }
        System.out.println("Wave 2 OK: 7 station cores, 5 footprints, teardown, ports, 96-tick ride/recovery, "+parts.size()+" parts + 5 assembled models and texture sets");
    }
}
