package dev.modmind.unbound_equipment;

import dev.modmind.unbound_equipment.Regulator.Action;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegulatorTest {
    @Test void weatherSetsBothFlagsAndKeepsClock(){
        for(int i=0;i<3;i++){
            Action a=Action.decode(i);
            assertTrue(a.weather());
            assertEquals(i!=0,a.rain());
            assertEquals(i==2,a.thunder());
            assertEquals(49129,a.time(49129));
            assertFalse(a.allowed(false,1000,false));
            assertTrue(a.allowed(true,0,false));
        }
    }
    @Test void phasesKeepDayNumberEvenInVacuum(){
        for(int i=0;i<4;i++){
            Action a=Action.decode(3+i);
            assertFalse(a.weather());
            assertTrue(a.allowed(false,0,false));
            assertEquals(48000+i*6000,a.time(71234));
        }
    }
    @Test void invalidPacketsAndCooldown(){
        assertNull(Action.decode(-1));
        assertNull(Action.decode(7));
        assertNull(Action.decode(Integer.MAX_VALUE));
        assertEquals(60,Regulator.COOLDOWN);
        for(Action a:Action.values()){
            assertFalse(a.allowed(true,9,true));
            assertTrue(a.allowed(true,10,true));
            assertTrue(a.allowed(true,0,false));
        }
    }
}
