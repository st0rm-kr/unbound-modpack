package dev.modmind.unbound_mega;

import dev.modmind.unbound_mega.core.OrbitalRules;
import dev.modmind.unbound_mega.core.type.DysonRing;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.energy.EnergyStorage;

final class Wave3AChecks {
    private static void require(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    static void wings(Map<BlockPos,String> blocks, BlockPos center) {
        for (int side : new int[]{-1,1}) {
            require("unbound:airlock_door".equals(blocks.get(center.offset(side*20,1,0))),"airlock");
            for (int y=1;y<=3;y++) for (int i=0;i<=1;i++) if (y!=1 || i!=0)
                require(!blocks.containsKey(center.offset(side*20,y,i*side)),"door clearance");
            for (int distance=21; distance<=33; distance++) {
                var deck=center.offset(side*distance,0,0);
                require(blocks.containsKey(deck) && !blocks.containsKey(deck.above()) && !blocks.containsKey(deck.above(2)),"walkway");
            }
        }
        for (var location : blocks.keySet()) {
            var local=location.subtract(center);
            int distance=Math.abs(local.getX());
            require(distance<23 || distance>33 || Math.abs(local.getZ())>8 || local.getY()<=0,"solar obstruction "+local);
        }
        require(blocks.containsValue("unbound:deck_bunk") && blocks.containsValue("unbound:hydroponics"),"crew wings");
    }

    static void run() throws IOException {
        var earth=ResourceLocation.parse("minecraft:overworld");
        var moon=ResourceLocation.parse("unbound:moon");
        require(OrbitalRules.localStation(earth,earth,1) && OrbitalRules.localStation(moon,moon,2)
                && !OrbitalRules.localStation(earth,moon,1) && !OrbitalRules.localStation(earth,earth,0),"local station");
        require(!OrbitalRules.canLaunch(false,49999) && OrbitalRules.canLaunch(false,50000)
                && OrbitalRules.canLaunch(true,0),"launch gate");
        var source=Path.of("src/main/java/dev/modmind/unbound_mega");
        require(Files.notExists(source.resolve("machine/ElevatorBridge.java")) &&
                !Files.readString(source.resolve("machine/MachineEntity.java")).contains("ElevatorBridge"),"passenger only");
        for (float radius : new float[]{12.2f,14.4f}) for (int layer=0;layer<4;layer++)
            require(OrbitalRules.ringRadius(radius,layer)>radius/Math.sqrt(1-radius*radius/576.),"perspective limb");
        var power=new EnergyStorage(50000);
        var grid=new DysonRing.Reading(1,0,0,20000);
        require(OrbitalRules.deliver(false,grid,power)==0 && OrbitalRules.deliver(true,new DysonRing.Reading(0,0,0,20000),power)==0
                && OrbitalRules.deliver(true,grid,power)==20000 && OrbitalRules.deliver(true,grid,power)==20000
                && OrbitalRules.deliver(true,grid,power)==10000 && power.getEnergyStored()==50000,"wireless FE");
        try (var files=Files.walk(Path.of("src/main/resources/data/unbound_mega/structure"))) {
            var templates=files.filter(path -> path.toString().endsWith(".nbt")).toList();
            require(templates.size()>=26,"station count");
            for (var path : templates) {
                var nbt=NbtIo.readCompressed(path,NbtAccounter.create(64000000));
                for (var state : nbt.getList("palette",Tag.TAG_COMPOUND))
                    require(!((CompoundTag)state).getString("Name").equals("unbound:ring_glass"),path.toString());
            }
        }
        System.out.println("Wave 3A OK: local passenger lift, FE gate, solar clearance, wireless FE, 20 templates");
    }
}
