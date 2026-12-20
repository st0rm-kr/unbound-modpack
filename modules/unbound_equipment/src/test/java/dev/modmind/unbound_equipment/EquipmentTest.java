package dev.modmind.unbound_equipment;

import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

final class EquipmentTest {
    private static Power battery(int max,int value){
        AtomicInteger stored=new AtomicInteger(value);
        return new Power(max,stored::get,stored::set);
    }
    @Test void sixSlotsRejectDuplicatesAndUnknownParts(){
        for(int i=0;i<6;i++) for(String key:Modules.ALL) assertTrue(Modules.accepts(i,key,false));
        assertFalse(Modules.accepts(6,Modules.BLINK,false));
        assertFalse(Modules.accepts(-1,Modules.BLINK,false));
        assertFalse(Modules.accepts(1,"unknown",false));
        assertFalse(Modules.accepts(2,Modules.VISOR,true));
    }
    @Test void removingAndReinstallingPreservesOtherSlots(){
        var slots=new java.util.ArrayList<String>(java.util.Collections.nCopies(6,null));
        java.util.function.Function<String,String> name=java.util.function.Function.identity();
        assertNull(Modules.replace(slots,5,Modules.FLIGHT,name));
        assertNull(Modules.replace(slots,0,Modules.VISOR,name));
        assertThrows(IllegalArgumentException.class,()->Modules.replace(slots,0,Modules.FLIGHT,name));
        assertEquals(Modules.FLIGHT,Modules.replace(slots,5,null,name));
        assertNull(slots.get(5));
        assertEquals(Modules.VISOR,Modules.replace(slots,0,Modules.FLIGHT,name));
        assertEquals(Modules.FLIGHT,slots.getFirst());
    }
    @Test void transferIsConservative(){
        var chest=battery(Power.SUIT,3000);
        var tool=battery(Power.TOOL,Power.TOOL-10);
        assertEquals(10,chest.supply(tool,2500));
        assertEquals(2990,chest.getEnergyStored());
        assertEquals(0,chest.supply(tool,2500));
        assertEquals(Power.TOOL,tool.getEnergyStored());
        var other=battery(Power.TOOL,0);
        assertEquals(2500,chest.supply(other,2500));
        assertEquals(490,chest.supply(other,2500));
        assertEquals(0,chest.getEnergyStored());
    }
    @Test void energyBoundsAndSimulation(){
        var cell=battery(Power.BUFFER,12);
        assertEquals(0,cell.extractEnergy(Integer.MIN_VALUE,false));
        assertEquals(0,cell.receiveEnergy(-1,false));
        assertEquals(12,cell.extractEnergy(Integer.MAX_VALUE,true));
        assertEquals(Power.BUFFER-12,cell.receiveEnergy(Integer.MAX_VALUE,true));
        assertFalse(cell.spend(13));
        assertEquals(12,cell.getEnergyStored());
        assertEquals(Power.BUFFER-12,cell.receiveEnergy(Integer.MAX_VALUE,false));
        assertTrue(cell.spend(Power.BUFFER));
        assertEquals(0,cell.extractEnergy(1,false));
    }
    @Test void closestViableElevationWins(){
        assertEquals(new Landing.Hit(4,-1),Landing.first((d,y)->d>4 || y==-1));
        assertEquals(new Landing.Hit(5,0),Landing.first((d,y)->d>4));
        assertEquals(new Landing.Hit(10,2),Landing.first((d,y)->d==10 && y==2));
    }
    @Test void unsafePathNeverFallsBackOutsideRange(){
        assertNull(Landing.first((d,y)->d<4 || d>10 || Math.abs(y)>2));
    }
}
