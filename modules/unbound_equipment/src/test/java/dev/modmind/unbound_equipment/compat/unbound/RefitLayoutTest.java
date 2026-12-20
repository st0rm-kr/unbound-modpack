package dev.modmind.unbound_equipment.compat.unbound;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RefitLayoutTest {
    @Test void slotPixelsRoundTripAndHitBoxesStaySeparate(){
        for(int[] size:new int[][]{{320,240},{427,240},{512,384},{854,480},{1024,768},
                {1280,720},{1366,768},{1920,1080},{2560,1080},{3840,2160}}){
            for(int gui=1;size[0]/gui>=320 && size[1]/gui>=240;gui++){
                for(float factor:new float[]{.5f,.75f,1f}){
                    float w=(float)size[0]/gui,h=(float)size[1]/gui;
                    float k=Math.max(.2f/gui,Math.min(w/1920,h/1080)*factor);
                    var l=new RefitLayout((w-1920*k)/2,(h-1080*k)/2,k,(int)Math.ceil(w),(int)Math.ceil(h));
                    for(int i=0;i<43;i++){
                        int x=l.slotX(i),y=l.slotY(i);
                        assertEquals(x,l.x(l.u(x)));
                        assertEquals(y,l.y(l.v(y)));
                        assertTrue(x>=1 && y>=1 && x+17<=w && y+17<=h,l+" slot "+i);
                        for(int j=0;j<i;j++){
                            int other=j;
                            assertTrue(Math.abs(x-l.slotX(j))>=18 || Math.abs(y-l.slotY(j))>=18,
                                ()->l+" overlap with "+other);
                        }
                    }
                }
            }
        }
    }
}
