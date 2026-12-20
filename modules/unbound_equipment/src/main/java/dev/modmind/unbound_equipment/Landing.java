package dev.modmind.unbound_equipment;

import java.util.function.BiPredicate;

public final class Landing {
    public record Hit(int distance,int offset) {}
    public static Hit first(BiPredicate<Integer,Integer> valid){
        for(int distance=4;distance<=10;distance++)
            for(int offset:new int[]{0,1,-1,2,-2})
                if(valid.test(distance,offset)) return new Hit(distance,offset);
        return null;
    }
}
