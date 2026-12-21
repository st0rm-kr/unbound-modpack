package dev.modmind.pocketbosses;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import dev.modmind.pocketbosses.api.*;

public final class PocketBossEntity extends TamableAnimal {
    private static EntityDataAccessor<Integer> integer() {
        return SynchedEntityData.defineId(PocketBossEntity.class,EntityDataSerializers.INT);
    }
    private static final EntityDataAccessor<String> BOSS = SynchedEntityData.defineId(PocketBossEntity.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> STYLE=integer(), LEVEL=integer(), CD=integer(), MAX_CD=integer(), GEAR=integer(), XP=integer(), LOVE=integer();
    private PetProgressionData growth = PetProgressionData.NEW;
    private PetEquipmentInventory gear = PetEquipmentInventory.EMPTY;
    private int cooldown;
    public int castAnimationTicks, strikeTicks;
    private Skills.Cast cast;

    public PocketBossEntity(EntityType<? extends PocketBossEntity> type,Level level) {
        super(type,level);
        setPersistenceRequired();
    }
    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.ATTACK_DAMAGE,4).add(Attributes.MAX_HEALTH,30)
            .add(Attributes.MOVEMENT_SPEED,.32).add(Attributes.STEP_HEIGHT,1);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(BOSS,"minecraft:ender_dragon");
        b.define(STYLE,0);
        b.define(LEVEL,1);
        b.define(CD,0);
        b.define(MAX_CD,400);
        b.define(GEAR,0);
        b.define(XP,0);
        b.define(LOVE,0);
    }
    public ResourceLocation bossId() { return ResourceLocation.parse(entityData.get(BOSS)); }
    public Signature style() { return Signature.values()[entityData.get(STYLE)]; }
    public int rank() { return entityData.get(LEVEL); }
    public int xp() { return entityData.get(XP); }
    public int affection() { return entityData.get(LOVE); }
    public int equipped() { return entityData.get(GEAR); }
    public int cooldown() { return level().isClientSide ? entityData.get(CD) : cooldown; }
    public int maxCooldown() { return entityData.get(MAX_CD); }
    public void cooldown(int ticks) { cooldown = ticks; entityData.set(CD,ticks); }
    public PetProgressionData progression() { return growth; }
    public PetEquipmentInventory equipment() { return gear; }
    public void equip(PetEquipmentSlot slot,ItemStack stack) { gear = gear.with(slot,stack); recalculate(); }
    public void preview(BossDefinition d) {
        entityData.set(BOSS,d.entityId().toString());
        entityData.set(STYLE,d.signature().ordinal());
    }
    @Override protected Component getTypeName() {
        return style().entity.equals(bossId()) ? style().label("boss") :
            Component.translatableWithFallback("entity."+bossId().toLanguageKey(),bossId().toString());
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1.2,true));
        goalSelector.addGoal(3,new FollowOwnerGoal(this,1.15,5,2));
        goalSelector.addGoal(4,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(5,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2,new OwnerHurtTargetGoal(this));
    }
    @Override public boolean isFood(ItemStack s) { return false; }
    @Override public AgeableMob getBreedOffspring(ServerLevel l, AgeableMob partner) { return null; }
    @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source) {
        return !style().hover && super.causeFallDamage(distance,multiplier,source);
    }
    @Override public boolean wantsToAttack(LivingEntity enemy,LivingEntity owner) { return canAttack(enemy); }
    @Override public boolean canAttack(LivingEntity enemy) {
        return !isOrderedToSit() && getOwner() instanceof ServerPlayer owner && !PlayerCodexData.of(owner).cosmeticsOnly
            && enemy!=this && enemy!=owner && !(enemy instanceof TamableAnimal pet && pet.isTame())
            && !(enemy instanceof OwnableEntity owned && owned.getOwnerUUID()!=null)
            && !(enemy instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse && horse.isTamed())
            && !owner.isAlliedTo(enemy) && !enemy.isAlliedTo(owner)
            && (!(enemy instanceof Player p) || owner.canHarmPlayer(p)) && super.canAttack(enemy);
    }
    @Override public boolean doHurtTarget(Entity target) {
        if (!(target instanceof LivingEntity living) || !canAttack(living)) return false;
        level().broadcastEntityEvent(this,(byte)61);
        float before = living.getHealth();
        boolean hit = super.doHurtTarget(target);
        if (hit) record(living,before);
        return hit;
    }
    void record(LivingEntity enemy,float before) {
        growth = growth.recordHit(before-enemy.getHealth(),!enemy.isAlive());
        if (!enemy.isAlive()) { growth=growth.addExperience(5); recalculate(); }
    }
    public void startCast(Skills.Cast action) {
        cast=action;
        cooldown(maxCooldown());
        level().broadcastEntityEvent(this,(byte)62);
    }
    @Override public void handleEntityEvent(byte event) {
        if (event==61) strikeTicks=9;
        else if (event==62) castAnimationTicks=23;
        else super.handleEntityEvent(event);
    }
    @Override public void tick() {
        super.tick();
        if (strikeTicks>0) strikeTicks--;
        if (castAnimationTicks>0) castAnimationTicks--;
        if (level().isClientSide || isRemoved()) return;
        if (getHealth()<=0) { die(damageSources().generic()); return; }
        if (cooldown>0 && (--cooldown%5==0)) entityData.set(CD,cooldown);
        if (getTarget()!=null && !canAttack(getTarget())) { setTarget(null); getNavigation().stop(); }
        if (isOrderedToSit()) {
            setInSittingPose(true);
            getNavigation().stop();
        } else if (tickCount%10==0 && getOwner()!=null && distanceToSqr(getOwner())>196 && !isLeashed() && !isPassenger()) {
            tryToTeleportToOwner();
        }
        if (cast!=null && !cast.tick(this)) cast=null;
        if (tickCount%200==0) recalculate();
    }
    private void recalculate() {
        var d = BossRegistry.active().get(bossId());
        if (d==null) return;
        preview(d);
        for (var unlock:d.skills()) if (unlock.available(growth)) growth=growth.unlockSkill(unlock.skillId());
        var stats = PetStatCalculator.calculate(d.stats(),growth,gear,Config.multipliers());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(stats.maxHp());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stats.attack());
        getAttribute(Attributes.ARMOR).setBaseValue(stats.armor());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(stats.moveSpeed());
        entityData.set(MAX_CD,stats.ultimateCooldown());
        entityData.set(LEVEL,growth.level());
        entityData.set(XP,growth.experience());
        entityData.set(LOVE,growth.affection());
        int used=0;
        for (var slot:PetEquipmentSlot.values()) if (!gear.get(slot).isEmpty()) used++;
        entityData.set(GEAR,used);
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand) {
        if (!isOwnedBy(player)) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer owner)) return InteractionResult.SUCCESS;
        ItemStack stack = owner.getItemInHand(hand);
        var food = PetFoods.INSTANCE.find(stack);
        if (owner.isShiftKeyDown()) {
            PlayerCodexData.of(owner).select(this);
            Network.sync(owner);
            owner.displayClientMessage(Component.translatable("msg.pocketbosses.primary",getName(),rank(),
                (int)getHealth(),growth.combatKills(),style().label("passive"),style().label("ultimate")),true);
        } else if (food.isPresent()) {
            var f=food.get();
            growth=growth.addExperience(f.bonusXp()).addAffection(f.affectionGain());
            recalculate();
            heal(f.healAmount());
            f.optionalEffect().ifPresent(effect -> addEffect(new MobEffectInstance(effect,f.durationTicks())));
            stack.consume(1,owner);
            owner.displayClientMessage(Component.translatable("msg.pocketbosses.fed",rank(),xp(),affection()),true);
        } else {
            setOrderedToSit(!isOrderedToSit());
            setInSittingPose(isOrderedToSit());
            setTarget(null);
            getNavigation().stop();
            owner.displayClientMessage(Component.translatable("msg.pocketbosses."+(isOrderedToSit()?"sit":"follow"),getName()),true);
        }
        celebrate();
        return InteractionResult.CONSUME;
    }
    public void celebrate() {
        if (!(level() instanceof ServerLevel l)) return;
        l.sendParticles(ParticleTypes.HEART,getX(),getY()+1,getZ(),4,.25,.2,.25,.02);
        l.sendParticles(style().particle,getX(),getY()+.6,getZ(),5,.3,.3,.3,.02);
        playSound(BuiltInRegistries.SOUND_EVENT.getOptional(style().sound).orElse(SoundEvents.ALLAY_AMBIENT_WITH_ITEM),.32f,1.85f);
    }
    public PetSnapshotComponent snapshot() {
        return new PetSnapshotComponent(bossId(),Optional.ofNullable(getOwnerUUID()),Optional.ofNullable(getCustomName()),
            growth,gear,cooldown,isOrderedToSit(),style().color,Optional.of(getUUID()));
    }
    private void restore(PetSnapshotComponent s) {
        entityData.set(BOSS,s.bossId().toString());
        s.ownerUuid().ifPresent(owner -> { setOwnerUUID(owner); setTame(true,false); });
        s.customName().ifPresent(this::setCustomName);
        growth=s.progression();
        gear=s.equipment();
        cooldown(s.cooldown());
        setOrderedToSit(s.sitting());
        setInSittingPose(s.sitting());
        recalculate();
    }
    public static PocketBossEntity spawn(ServerLevel level, Vec3 pos, PetSnapshotComponent s, ServerPlayer hatcher) {
        if (!BossRegistry.active().containsKey(s.bossId()) || (hatcher==null && s.ownerUuid().isEmpty())) return null;
        var pet = ModMindEntry.PET.get().create(level);
        if (pet==null) return null;
        pet.moveTo(pos.x,pos.y,pos.z,0,0);
        if (!level.noCollision(pet) || !level.getWorldBorder().isWithinBounds(pet.blockPosition())) return null;
        pet.restore(s);
        if (hatcher!=null) pet.tame(hatcher);
        else s.identity().ifPresent(pet::setUUID);
        pet.setHealth(pet.getMaxHealth());
        return level.addFreshEntity(pet)?pet:null;
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("PocketBoss",PetSnapshotComponent.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE),snapshot()).getOrThrow());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("PocketBoss")) restore(PetSnapshotComponent.CODEC.parse(
            registryAccess().createSerializationContext(NbtOps.INSTANCE),tag.get("PocketBoss")).getOrThrow());
    }
    @Override public void die(DamageSource source) {
        if (!(level() instanceof ServerLevel l) || isRemoved()) return;
        var core = new ItemStack(ModMindEntry.CORE.get());
        core.set(ModMindEntry.SNAPSHOT.get(),snapshot());
        var drop = new ItemEntity(l,getX(),getY()+.25,getZ(),core);
        DormantBossCoreItem.protect(drop);
        if (!l.addFreshEntity(drop)) { setHealth(1); return; }
        l.sendParticles(ParticleTypes.SOUL,getX(),getY()+.6,getZ(),28,.3,.45,.3,.08);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME,1,.6f);
        if (getOwner() instanceof ServerPlayer owner) owner.displayClientMessage(Component.translatable("msg.pocketbosses.down",getName()),false);
        discard();
    }
}
