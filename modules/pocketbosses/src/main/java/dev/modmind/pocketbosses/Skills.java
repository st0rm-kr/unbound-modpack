package dev.modmind.pocketbosses;

import java.util.*;
import dev.modmind.pocketbosses.api.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import static dev.modmind.pocketbosses.Signature.*;
import static dev.modmind.pocketbosses.Signature.Pattern.*;

public final class Skills {
    private static final Map<ResourceLocation,IPetSkill> SKILLS = new HashMap<>();
    static {
        for (var d:BossRegistry.BUILTINS) for (var skill:d.skills())
            register(new Binding(skill.skillId(),skill.slot(),d.signature()));
    }
    public static void register(IPetSkill skill) {
        if (SKILLS.putIfAbsent(skill.id(),skill)!=null) throw new IllegalArgumentException("Duplicate skill "+skill.id());
    }
    public static IPetSkill find(ResourceLocation id) { return SKILLS.get(id); }
    private record Binding(ResourceLocation id, PetSkillSlot slot, Signature signature) implements IPetSkill {
        @Override public void execute(PocketBossEntity pet, ServerPlayer owner) {
            if (slot==PetSkillSlot.PASSIVE) applyPassive(signature,owner);
            else pet.startCast(new Cast(owner,pet,signature));
        }
    }
    public static void use(PocketBossEntity pet,ServerPlayer owner,PetSkillSlot slot) {
        var def=BossRegistry.active().get(pet.bossId());
        if (!pet.isAwake() || !pet.isAlive() || def==null || PlayerCodexData.of(owner).cosmeticsOnly || !pet.isOwnedBy(owner) || pet.isOrderedToSit()) return;
        for (var spec:def.skills()) {
            if (spec.slot()==slot && spec.available(pet.progression()) && find(spec.skillId())!=null) {
                find(spec.skillId()).execute(pet,owner);
                return;
            }
        }
    }
    private static void applyPassive(Signature s,ServerPlayer p) {
        var level=p.serverLevel();
        var pos=p.blockPosition();
        var floor=level.getBlockState(pos.below());
        boolean daylight=level.isDay() && level.canSeeSky(pos);
        boolean cold=level.getBiome(pos).value().coldEnoughToSnow(pos);
        boolean active=switch(s) {
            case WITHER, NIGHT_LICH, TWILIGHT_LICH -> !level.isDay();
            case WARDEN -> !level.canSeeSky(pos);
            case NETHERITE_MONSTROSITY -> p.isInLava() || level.getBlockStates(p.getBoundingBox().inflate(3))
                .anyMatch(b -> b.getFluidState().is(net.minecraft.tags.FluidTags.LAVA));
            case ENDER_GUARDIAN -> p.getHealth()>=p.getMaxHealth();
            case THE_LEVIATHAN, SCYLLA, KRAKEN -> p.isInWaterOrRain();
            case ANCIENT_REMNANT -> level.getBiome(pos).value().getBaseTemperature()>1;
            case MALEDICTUS, INFERNAL_DRAGON -> p.getHealth()<=p.getMaxHealth()/2;
            case OBSIDILITH -> p.getDeltaMovement().horizontalDistanceSqr()<.001;
            case VOID_BLOSSOM, UMVUTHI -> daylight;
            case FROSTMAW, YETI -> cold || floor.is(BlockTags.SNOW);
            case FERROUS_WROUGHTNAUT, KNIGHT_PHANTOM -> p.isShiftKeyDown();
            case UNDERWORLD_KNIGHT -> p.isBlocking();
            case SANDWORM -> floor.is(BlockTags.SAND);
            case NAGA -> p.isSprinting();
            case MINOSHROOM -> p.getFoodData().getFoodLevel()<10 && p.tickCount%100==0;
            case HYDRA -> p.getHealth()<=p.getMaxHealth()/3;
            case SNOW_QUEEN -> floor.is(BlockTags.ICE);
            default -> true;
        };
        if (!active) return;
        int ticks = s==MINOSHROOM?1:s.passive==MobEffects.NIGHT_VISION?240:60;
        p.addEffect(new MobEffectInstance(s.passive,ticks,0,true,false,true));
        if (s==KRAKEN || s==UR_GHAST) p.addEffect(new MobEffectInstance(
            s==KRAKEN?MobEffects.DOLPHINS_GRACE:MobEffects.JUMP,60,0,true,false,false));
    }

    /** Lock aim at wind-up. All trails and hit volumes use the same server-side segment. */
    static final class Cast {
        private final Signature s;
        private final Vec3 origin, aim, end, side;
        private final SkillPath path;
        private final float yaw, pitch, height, drop;
        private final Set<UUID> struck=new HashSet<>();
        private final DustParticleOptions dust;
        private int age;
        private List<LivingEntity> candidates=List.of();
        Cast(ServerPlayer owner,PocketBossEntity pet,Signature style) {
            s=style;
            var level=owner.serverLevel();
            origin=owner.getEyePosition();
            aim=owner.getLookAngle();
            yaw=owner.getYRot();
            pitch=owner.getXRot();
            height=owner.getEyeHeight();
            double reach=switch(s.pattern) { case ARC,RING -> 5; case CONE,WAVE -> 10; default -> 20; };
            Vec3 stop=level.clip(new ClipContext(origin,origin.add(aim.scale(reach)),ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,owner)).getLocation();
            if (s.pattern==PULL || s.pattern==METEOR || s.pattern==STORM || s.pattern==BLOOM) {
                for (var target:level.getEntitiesOfClass(LivingEntity.class,new AABB(origin,stop).inflate(2),e -> valid(pet,e)))
                    stop=target.getBoundingBox().inflate(.55).clip(origin,stop).orElse(stop);
            }
            end=stop;
            path=SkillPath.of(origin,end,aim);
            side=path.side();
            // Only decals project to the floor. Strike coordinates remain exactly on the locked path.
            var ground=level.clip(new ClipContext(end.add(0,.02,0),end.add(0,-4,0),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner));
            drop=ground.getType()==HitResult.Type.MISS?0:(float)Math.max(0,end.y-ground.getLocation().y);
            dust=new DustParticleOptions(Vec3.fromRGB24(s.color).toVector3f(),1.2f);
            pet.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE,.55f,1.6f);
        }
        private boolean valid(PocketBossEntity pet,LivingEntity e) {
            return e.isAlive() && pet.canAttack(e) && (e instanceof Enemy || e==pet.getTarget() ||
                pet.getOwner()!=null && e==pet.getOwner().getLastHurtMob());
        }
        boolean tick(PocketBossEntity pet) {
            if (!(pet.getOwner() instanceof ServerPlayer owner) || owner.level()!=pet.level() || pet.isOrderedToSit()
                    || PlayerCodexData.of(owner).cosmeticsOnly || !owner.isAlive()) return false;
            var level=owner.serverLevel();
            int t=age++-4;
            if (t<0) { emit(level,pet.getEyePosition().add(0,-t*.12,0),2); return true; }
            if (t==0) {
                PocketBossVfxEntity.spawn(level,s,path,yaw,pitch,height,drop);
                level.playSound(null,pet.blockPosition(),BuiltInRegistries.SOUND_EVENT.getOptional(s.sound)
                    .orElse(SoundEvents.PLAYER_ATTACK_STRONG),SoundSource.PLAYERS,.8f,1.1f+s.ordinal()*.014f);
            }
            candidates=level.getEntitiesOfClass(LivingEntity.class,new AABB(origin,end).inflate(6),
                enemy -> !struck.contains(enemy.getUUID()) && valid(pet,enemy));
            double f=(t+1)/(double)SkillPath.TRAVEL;
            switch(s.pattern) {
                case BEAM -> {
                    if (s==WARDEN && t==0) level.sendParticles(ParticleTypes.SONIC_BOOM,
                        origin.x,origin.y,origin.z,1,0,0,0,0);
                    if (t%3==0) for (int i=0;i<=30;i++) {
                        Vec3 beam=origin.lerp(end,i/30d);
                        emit(level,beam.add(side.scale(.13*Math.sin(i+t))),1);
                        hit(level,pet,beam,.85);
                    }
                }
                case VOLLEY -> {
                    for (int i=-1;i<=1;i++) {
                        Vec3 bolt=path.volley(f,i);
                        emit(level,bolt,4);
                        hitSegment(level,pet,bolt,1);
                    }
                }
                case CONE,WAVE -> {
                    for (int i=-3;i<=3;i++) {
                        Vec3 front=path.front(f,i,s.pattern==CONE);
                        emit(level,front,2);
                        hit(level,pet,front,1.15);
                    }
                }
                case ARC,RING -> {
                    for (int i=0;i<24;i++) {
                        double angle=i*Math.PI/12;
                        Vec3 v=new Vec3(Math.cos(angle),0,Math.sin(angle));
                        if (s.pattern==ARC && v.dot(aim)<.14) continue;
                        Vec3 spot=path.sweep(f,angle);
                        emit(level,spot,1);
                        hit(level,pet,spot,1.05);
                    }
                }
                case METEOR,STORM -> {
                    int rays=s.pattern==METEOR?1:5;
                    for (int i=0;i<rays;i++) {
                        var base=path.storm(i);
                        emit(level,base.add(0,8*(1-f),0),5);
                        if (t==SkillPath.TRAVEL-1) { hit(level,pet,base,rays==1?4:2.3); emit(level,base,15); }
                    }
                }
                case PULL,BLOOM -> {
                    for (int i=0;i<12;i++) {
                        double a=i*Math.PI/6+f*3;
                        double r=s.pattern==PULL?4*(1-f):f*(2.8+Math.sin(a*5));
                        emit(level,end.add(Math.cos(a)*r,f*.75,Math.sin(a)*r),2);
                    }
                    if (t==3) hit(level,pet,end,4.2);
                }
            }
            if (t==(s.pattern==BEAM?0:s.pattern==PULL || s.pattern==BLOOM?3:SkillPath.TRAVEL-1)) {
                var contact=s.pattern==RING?origin.add(0,-height+.1,0):s.pattern==ARC?
                    path.sweep(1,Math.atan2(aim.z,aim.x)):end;
                var sound=s.freezesWater()?SoundEvents.GLASS_BREAK:s.impact==Impact.BURN?
                    SoundEvents.FIRECHARGE_USE:SoundEvents.AMETHYST_BLOCK_CHIME;
                level.playSound(null,contact.x,contact.y,contact.z,sound,SoundSource.PLAYERS,.55f,.78f);
                level.sendParticles(dust,contact.x,contact.y,contact.z,16,.42,.28,.42,.04);
                level.sendParticles(ParticleTypes.END_ROD,contact.x,contact.y,contact.z,6,.18,.12,.18,.055);
            }
            return t<SkillPath.TRAVEL-1;
        }
        private void emit(ServerLevel level,Vec3 v,int n) {
            level.sendParticles(dust,v.x,v.y,v.z,n,.09,.09,.09,0);
            if (s.particle!=ParticleTypes.SONIC_BOOM && level.random.nextInt(3)==0)
                level.sendParticles(s.particle,v.x,v.y,v.z,1,.07,.07,.07,.015);
        }
        private void hitSegment(ServerLevel level,PocketBossEntity pet,Vec3 v,double r) {
            hit(level,pet,v,r);
            hit(level,pet,v.subtract(aim.scale(.7)),r);
        }
        private void hit(ServerLevel level,PocketBossEntity pet,Vec3 v,double r) {
            var box=AABB.ofSize(v,2*r,2*r,2*r);
            for (var e:candidates) {
                if (!box.intersects(e.getBoundingBox()) || struck.contains(e.getUUID())
                        || !pet.getOwner().hasLineOfSight(e)) continue;
                struck.add(e.getUUID());
                float before=e.getHealth();
                float damage=(float)pet.getAttributeValue(Attributes.ATTACK_DAMAGE)*2.4f+(s.impact==Impact.HARM?5:2);
                if (!e.hurt(level.damageSources().mobAttack(pet),damage)) continue;
                pet.record(e,before);
                if (s.pattern==PULL) e.push(end.subtract(e.position()).normalize().scale(1.2));
                else if (s.pattern==RING || s.pattern==WAVE) e.push(e.position().subtract(origin).normalize().scale(.85));
                switch(s.impact) {
                    case BURN -> e.igniteForSeconds(4);
                    case LIFT -> e.push(0,.85,0);
                    case FREEZE -> { e.setTicksFrozen(200); debuff(e,MobEffects.MOVEMENT_SLOWDOWN,100,3); }
                    case WITHER -> debuff(e,MobEffects.WITHER,80,1);
                    case POISON -> debuff(e,MobEffects.POISON,100,1);
                    case FATIGUE -> debuff(e,MobEffects.DIG_SLOWDOWN,160,2);
                    case WEAK -> debuff(e,MobEffects.WEAKNESS,140,1);
                    case BLIND -> { debuff(e,MobEffects.BLINDNESS,100,0); debuff(e,MobEffects.MOVEMENT_SLOWDOWN,80,2); }
                    case STUN -> debuff(e,MobEffects.MOVEMENT_SLOWDOWN,40,6);
                    case SHOCK -> { e.push(0,.4,0); debuff(e,MobEffects.WEAKNESS,80,2); }
                    case SLOW -> debuff(e,MobEffects.MOVEMENT_SLOWDOWN,100,1);
                    case DEAF -> { e.push(aim.scale(1.25)); debuff(e,MobEffects.DARKNESS,80,0); }
                    case HARM -> debuff(e,MobEffects.WEAKNESS,60,0);
                }
            }
        }
        private static void debuff(LivingEntity e,Holder<MobEffect> effect,int ticks,int strength) {
            e.addEffect(new MobEffectInstance(effect,ticks,strength));
        }
    }
}
