package dev.modmind.unbound_equipment;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.entity.*;
import static dev.modmind.unbound_equipment.ModMindEntry.*;

public final class Modules {
    public static final String VISOR="visor_module", STRIDE="thruster_stride_module", FLIGHT="vector_flight_module",
        SHIELD="thermal_shield_module", BLINK="phase_blink_module";
    public static final List<String> ALL=List.of(VISOR,STRIDE,FLIGHT,SHIELD,BLINK);
    public static final int SLOTS=6;
    public static ItemStack chest(LivingEntity e){ return e.getItemBySlot(EquipmentSlot.CHEST); }
    public static boolean armor(ItemStack s){return s.is(item("unbound_chestplate"));}
    public static boolean full(LivingEntity e){
        return armor(chest(e)) && e.getItemBySlot(EquipmentSlot.HEAD).is(item("unbound_helmet"))
            && e.getItemBySlot(EquipmentSlot.LEGS).is(item("unbound_leggings"))
            && e.getItemBySlot(EquipmentSlot.FEET).is(item("unbound_boots"));
    }
    public static boolean installed(ItemStack s,String module){
        return armor(s) && s.getOrDefault(BAY.get(),ItemContainerContents.EMPTY).stream().anyMatch(v->v.is(item(module)));
    }
    public static <T> T replace(List<T> slots,int index,T value,java.util.function.Function<T,String> moduleId){
        if(slots.size()!=SLOTS || index<0 || index>=SLOTS) throw new IllegalArgumentException("Invalid module bay");
        String key=moduleId.apply(value);
        if(key!=null){
            boolean duplicate=false;
            for(int i=0;i<SLOTS;i++) if(i!=index && key.equals(moduleId.apply(slots.get(i)))) duplicate=true;
            if(!accepts(index,key,duplicate)) throw new IllegalArgumentException("Invalid module: "+key);
        }
        return slots.set(index,value);
    }
    public static boolean accepts(int slot,String module,boolean duplicate){
        return slot>=0 && slot<SLOTS && ALL.contains(module) && !duplicate;
    }
}
