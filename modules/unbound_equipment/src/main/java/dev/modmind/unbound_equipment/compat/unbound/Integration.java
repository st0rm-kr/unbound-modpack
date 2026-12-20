package dev.modmind.unbound_equipment.compat.unbound;

import me.moltea.unbound.api.*;
import me.moltea.unbound.api.life.*;
import me.moltea.unbound.api.space.Ships;
import dev.modmind.unbound_equipment.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import java.util.WeakHashMap;
import static dev.modmind.unbound_equipment.Modules.*;
import static dev.modmind.unbound_equipment.ModMindEntry.*;

// NeoForgePlatform scans the owning mod file for direct implementations.
public final class Integration implements UnboundAddon {
    private static final WeakHashMap<LivingEntity,Integer> recycle=new WeakHashMap<>();
    public void register(AddonContext context){
        for(String key:ALL){
            var spec=SuitModuleSpec.of(context.id(key));
            if(key.equals(SHIELD)) spec.protects(SuitProtection.ACID,0.8f).protects(SuitProtection.RADIATION,0.8f);
            Spacesuit.addModule(context,key,spec);
        }
        LifeEvents.CLIMATE.register((p,local,felt)->full(p)?0f:
            felt!=0 && active(p,SHIELD) && spend(p,1)?felt*0.12f:felt);
        LifeEvents.OXYGEN_USE.register((e,n)->{
            if(n<=0 || full(e)) return Math.min(0,n);
            if(!active(e,SHIELD) || !spend(e,1)) return n;
            int total=recycle.getOrDefault(e,0)+n;
            recycle.put(e,total%4);
            return total/4;
        });
    }
    public static boolean active(LivingEntity e,String name){
        if(armor(chest(e))) return installed(chest(e),name);
        return Spacesuit.worn(e) && Spacesuit.modules(e).stream().anyMatch(s->s.is(item(name)));
    }
    public static boolean powered(LivingEntity e){
        return armor(chest(e)) || Spacesuit.worn(e) && Spacesuit.charge(e)>0;
    }
    public static boolean spend(LivingEntity e,int units){
        if(armor(chest(e))) return true;
        int charge=Spacesuit.charge(e);
        if(charge<units) return false;
        Spacesuit.setCharge(e,charge-units);
        return true;
    }
    public static boolean safe(ServerPlayer p){
        return Ships.of(p)==null && (full(p) || Environment.breathes(p) || Environment.breathable(p.serverLevel(),p.position()));
    }
    public static float gravity(ServerPlayer p){return Environment.gravity(p);}
    public static Network.Scan scan(ServerPlayer p,java.util.List<net.minecraft.core.BlockPos> targets){
        return new Network.Scan(gravity(p),Environment.breathable(p.serverLevel(),p.position()),full(p)?-1:Spacesuit.oxygen(p),
            Environment.localHeat(p),Environment.acidity(p),targets);
    }
}
