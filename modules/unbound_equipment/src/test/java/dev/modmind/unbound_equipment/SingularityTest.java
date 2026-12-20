package dev.modmind.unbound_equipment;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SingularityTest {
    @Test void perpetualSourceNeverConsumesOrAcceptsCharge(){
        var core=Power.PERPETUAL;
        var stored=new AtomicInteger();
        var scanner=new Power(Power.TOOL,stored::get,stored::set);
        assertFalse(core.canReceive());
        assertEquals(0,core.receiveEnergy(50000,false));
        for(int i=0;i<80;i++) assertEquals(2500,core.supply(scanner,2500));
        assertEquals(Power.TOOL,stored.get());
        assertEquals(0,core.supply(scanner,2500));
        assertTrue(core.spend(Power.SUIT));
        assertEquals(core.getMaxEnergyStored(),core.getEnergyStored());
    }
    @Test void annihilationUsesFloorThenScalesWithBossHealth(){
        assertEquals(120f,Singularity.damage(20));
        assertEquals(120f,Singularity.damage(800),0.0001f);
        assertEquals(1500f,Singularity.damage(10000),0.001f);
        assertTrue(Singularity.inWave(4.5*4.5));
        assertFalse(Singularity.inWave(4.51*4.51));
        assertEquals(4,Singularity.STRIKE_TICKS);
        assertEquals(10,Singularity.BLINK_TICKS);
    }
    @Test void damageTypeAndBypassTagsArePackaged() throws Exception {
        var root="/data/unbound_equipment/damage_type/annihilation.json";
        try(var in=new InputStreamReader(getClass().getResourceAsStream(root),StandardCharsets.UTF_8)){
            assertEquals("never",JsonParser.parseReader(in).getAsJsonObject().get("scaling").getAsString());
        }
        for(var key:List.of("armor","shield","effects","cooldown","invulnerability","enchantments","resistance")){
            var path="/data/minecraft/tags/damage_type/bypasses_"+key+".json";
            try(var in=new InputStreamReader(getClass().getResourceAsStream(path),StandardCharsets.UTF_8)){
                var tag=JsonParser.parseReader(in).getAsJsonObject();
                assertFalse(tag.get("replace").getAsBoolean());
                assertEquals("unbound_equipment:annihilation",tag.getAsJsonArray("values").get(0).getAsString());
            }
        }
    }
}
