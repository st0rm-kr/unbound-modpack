package dev.modmind.unbound_equipment;

import dev.modmind.unbound_equipment.compat.unbound.Integration;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.minecraft.world.entity.Entity;
import static dev.modmind.unbound_equipment.Modules.*;
import static dev.modmind.unbound_equipment.ModMindEntry.*;

@EventBusSubscriber(modid=ID)
public final class Systems {
    private static final Map<ServerPlayer,State> states=new WeakHashMap<>();
    private static final class State {
        int flags,until,nextBlink,nextStrike;
        Entity pending;
        BlockPos ground;
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
    }
    static void input(ServerPlayer p,int bits){
        if(!p.isAlive() || p.isSpectator() || p.isPassenger() || p.isSleeping()) return;
        var s=states.computeIfAbsent(p,k->new State());
        s.flags=bits&127;
        s.until=p.tickCount+8;
        if((bits&128)!=0 && p.tickCount>=s.nextBlink && Integration.active(p,BLINK)){
            s.nextBlink=p.tickCount+Singularity.BLINK_TICKS;
            Blink.run(p);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void damage(LivingIncomingDamageEvent event){
        if(event.getEntity() instanceof Player p && full(p)){
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void damagePreHighest(LivingDamageEvent.Pre event){
        if(event.getEntity() instanceof Player p && full(p)){
            event.setNewDamage(0f);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damagePreLowest(LivingDamageEvent.Pre event){
        if(event.getEntity() instanceof Player p && full(p)){
            event.setNewDamage(0f);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void effectApplicable(MobEffectEvent.Applicable event){
        if(event.getEntity() instanceof Player p && full(p)
                && event.getEffectInstance().getEffect().value().getCategory()==MobEffectCategory.HARMFUL){
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void death(LivingDeathEvent event){
        if(event.getEntity() instanceof Player p && full(p)){
            event.setCanceled(true);
            p.deathTime=0;
            p.setHealth(Math.max(20f,p.getMaxHealth()));
        }
    }

    // Resolve direct melee & ranged attacks through 5-stage Causality Annihilation (including Creative players & multi-part Bosses!).
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void melee(AttackEntityEvent event){
        if(event.getEntity() instanceof ServerPlayer p && full(p) && !p.isSpectator()){
            var target=event.getTarget();
            if(target!=null && target!=p) queue(p,target);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void ranged(LivingIncomingDamageEvent event){
        if(!event.getSource().is(GodGuard.STRIKE) && event.getSource().getEntity() instanceof ServerPlayer p
                && full(p) && event.getEntity()!=p && !GodGuard.FORCE_KILLING.get()){
            queue(p,event.getEntity());
        }
    }
    private static void queue(ServerPlayer p,Entity target){
        if(target==null || target==p || p.isSpectator() || !full(p)) return;
        if(target instanceof Player victim && full(victim)) return;
        var state=states.computeIfAbsent(p,k->new State());
        if(p.tickCount<state.nextStrike && state.pending!=null) return;
        state.nextStrike=p.tickCount+Singularity.STRIKE_TICKS;
        state.pending=target;
    }
    private static void strike(ServerPlayer p,Entity target){
        GodGuard.annihilate(p,target);
    }

    private static final String GRANTED=ID+":granted_flight";
    private static void flight(ServerPlayer p){
        var data=p.getPersistentData();
        var abilities=p.getAbilities();
        if(p.isCreative() || p.isSpectator()){
            data.remove(GRANTED);
            return;
        }
        if(installed(chest(p),FLIGHT)){
            if(abilities.mayfly) return;
            data.putBoolean(GRANTED,true);
            abilities.mayfly=true;
        }else{
            if(!data.getBoolean(GRANTED)) return;
            data.remove(GRANTED);
            abilities.mayfly=false;
            // Other NeoForge flight modifiers (including pylons) still grant flight independently.
            if(!p.mayFly()) abilities.flying=false;
        }
        p.onUpdateAbilities();
    }

    private static void sustain(ServerPlayer p){
        for(var effect:List.copyOf(p.getActiveEffects()))
            if(effect.getEffect().value().getCategory()==MobEffectCategory.HARMFUL)
                p.removeEffect(effect.getEffect());
        p.setAirSupply(p.getMaxAirSupply());
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(20);
        p.clearFire();
    }

    private static void rescue(ServerPlayer p,State state){
        var level=p.serverLevel();
        if(state.dimension!=level.dimension()){
            state.dimension=level.dimension();
            state.ground=null;
        }
        if(p.getY()>=level.getMinBuildHeight()-24){
            if(p.onGround() && !level.isOutsideBuildHeight(p.blockPosition())
                && level.getBlockState(p.blockPosition().below()).isSolid()) state.ground=p.blockPosition();
            return;
        }
        var surface=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.blockPosition());
        if(surface.getY()<=level.getMinBuildHeight() || !level.getBlockState(surface.below()).isSolid())
            surface=state.ground!=null?state.ground:level.getSharedSpawnPos();
        if(!level.getWorldBorder().isWithinBounds(surface)) surface=level.getSharedSpawnPos();
        int top=level.getMaxBuildHeight()-3;
        var to=surface.atY(Math.min(top,surface.getY()+160));
        // Search down through any ceiling for a clear arrival volume.
        while(to.getY()>level.getMinBuildHeight() && (!level.isEmptyBlock(to) || !level.isEmptyBlock(to.above())))
            to=to.below();
        if(to.getY()<=level.getMinBuildHeight()) to=surface.atY(level.getMaxBuildHeight()+2);
        p.stopRiding();
        p.teleportTo(to.getX()+0.5,to.getY(),to.getZ()+0.5);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked=true;
        p.resetFallDistance();
    }

    private static void modifier(AttributeInstance attr,String name,double value,boolean enabled){
        modifier(attr,name,value,enabled,AttributeModifier.Operation.ADD_VALUE);
    }
    private static void modifier(AttributeInstance attr,String name,double value,boolean enabled,AttributeModifier.Operation op){
        if(attr==null) return;
        var key=id(name);
        if(!enabled) {if(attr.getModifier(key)!=null) attr.removeModifier(key);}
        else if(attr.getModifier(key)==null) attr.addTransientModifier(new AttributeModifier(key,value,op));
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)) return;
        boolean sealed=full(p);
        var state=states.computeIfAbsent(p,k->new State());
        flight(p);
        var target=state.pending;
        state.pending=null;
        if(target!=null && sealed && !p.isSpectator()) strike(p,target);
        if(sealed){
            // Anti-save-corruption & anti-fake-death softlock hardening every single tick!
            p.deathTime=0;
            p.hurtTime=0;
            if(!Float.isFinite(p.getYRot())) p.setYRot(0f);
            if(!Float.isFinite(p.getXRot())) p.setXRot(0f);
            if(GodGuard.isCorruptVelocity(p.getDeltaMovement())){
                p.setDeltaMovement(Vec3.ZERO);
                p.hurtMarked=true;
            }
            if(GodGuard.isCorruptCoord(p.getX(),p.getY(),p.getZ())){
                var safe=state.ground!=null?state.ground:p.serverLevel().getSharedSpawnPos();
                p.teleportTo(safe.getX()+0.5,safe.getY()+1.0,safe.getZ()+0.5);
                p.setDeltaMovement(Vec3.ZERO);
                p.hurtMarked=true;
            }
            var maxHpAttr=p.getAttribute(Attributes.MAX_HEALTH);
            if(maxHpAttr!=null && (!Double.isFinite(maxHpAttr.getValue()) || maxHpAttr.getValue()<20.0)){
                for(var mod:List.copyOf(maxHpAttr.getModifiers())){
                    if(!Double.isFinite(mod.amount()) || mod.amount()<0) maxHpAttr.removeModifier(mod.id());
                }
            }
            p.setHealth(Math.max(20f,p.getMaxHealth()));
        }
        modifier(p.getAttribute(Attributes.ARMOR),"armor",40,sealed);
        modifier(p.getAttribute(Attributes.ARMOR_TOUGHNESS),"toughness",40,sealed);
        modifier(p.getAttribute(Attributes.KNOCKBACK_RESISTANCE),"knockback",1,sealed);
        var health=p.getAttribute(Attributes.MAX_HEALTH);
        boolean removingHealth=!sealed && health!=null && health.getModifier(id("health"))!=null;
        modifier(health,"health",80,sealed);
        modifier(p.getAttribute(Attributes.MOVEMENT_SPEED),"speed",0.4,sealed,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modifier(p.getAttribute(Attributes.BLOCK_INTERACTION_RANGE),"reach",2.5,sealed);
        modifier(p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE),"attack_reach",2.5,sealed);
        modifier(p.getAttribute(Attributes.BLOCK_BREAK_SPEED),"break_speed",3,sealed);
        if(sealed && p.isAlive()){
            rescue(p,state);
            if(p.tickCount%5==0) sustain(p);
        }else if(removingHealth && p.getHealth()>p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        modifier(p.getAttribute(Attributes.SUBMERGED_MINING_SPEED),"mining",0.8,sealed);
        modifier(p.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY),"swim",1,sealed);
        boolean poweredSuit=armor(chest(p));
        if(poweredSuit && p.tickCount%5==0){
            var source=Power.of(chest(p));
            for(int i=0;i<p.getInventory().getContainerSize();i++){
                var stack=p.getInventory().getItem(i);
                if(stack.is(SCANNER.get())) source.supply(Power.of(stack),2500);
            }
        }
        int flags=p.tickCount>state.until?0:state.flags;
        boolean free=p.isAlive() && !p.isPassenger() && !p.isSleeping() && !p.isSpectator() && !p.getAbilities().flying;
        boolean stride=free && (p.isSprinting() || (flags&4)!=0) && Integration.active(p,STRIDE);
        modifier(p.getAttribute(Attributes.STEP_HEIGHT),"stride",0.65,stride && p.isSprinting() && Integration.powered(p));
        if(!free) return;
        if(!poweredSuit && (flags&1)!=0 && p.tickCount%20==0 && Integration.active(p,VISOR)) Integration.spend(p,1);
        if(!poweredSuit && (flags&2)!=0 && Integration.active(p,FLIGHT) && Integration.safe(p) && Integration.spend(p,2)){
            int f=((flags&8)!=0?1:0)-((flags&16)!=0?1:0);
            int side=((flags&32)!=0?1:0)-((flags&64)!=0?1:0);
            Vec3 look=p.getLookAngle();
            Vec3 motion=look.scale(f).add(new Vec3(look.z,0,-look.x).normalize().scale(side));
            if((flags&4)!=0) motion=motion.add(0,1,0);
            if(p.isShiftKeyDown()) motion=motion.add(0,-1,0);
            p.setDeltaMovement(motion.normalize().scale(0.46));
            p.hurtMarked=true;
            p.resetFallDistance();
        }else if(stride && (flags&4)!=0 && p.getDeltaMovement().y< -0.12 && Integration.gravity(p)<1 && (poweredSuit || Integration.spend(p,1))){
            p.setDeltaMovement(p.getDeltaMovement().multiply(1,0,1).add(0,-0.1,0));
            p.hurtMarked=true;
            p.resetFallDistance();
        }
    }
}
