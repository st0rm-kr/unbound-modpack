package dev.modmind.pocketbosses;

import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.*;
import dev.modmind.pocketbosses.api.*;

/** Development-only. Neither the test class nor the fixture is shipped in the mod jar. */
@GameTestHolder(ModMindEntry.MOD_ID)
@PrefixGameTestTemplate(false)
public class PocketBossGameTests {
    private static net.neoforged.neoforge.common.util.FakePlayer participant(GameTestHelper h,String name,int x,int z) {
        var level=h.getLevel();
        var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));
        h.setBlock(x,1,z,Blocks.STONE);
        player.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x,2,z))));
        level.addNewPlayer(player);
        return player;
    }

    private static PocketBossEntity companion(GameTestHelper h,ServerPlayer owner,Signature type,int x) {
        h.setBlock(x,1,1,Blocks.STONE);
        var snapshot=PetSnapshotComponent.fresh(type.entity,owner.getUUID(),type.color);
        var pet=PocketBossEntity.spawn(h.getLevel(),Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x,2,1))),snapshot,null);
        h.assertTrue(pet!=null,"could not spawn "+type);
        pet.setNoAi(true);
        return pet;
    }

    // FakePlayer has no connection driving doTick. Dispatch the same server event at a controlled tick.
    private static void tickOwner(ServerPlayer owner,int tick) {
        owner.tickCount=tick;
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(owner));
    }

    @GameTest(template="ritual_test")
    public static void sittingPrimaryTransfersPassive(GameTestHelper h) {
        var owner=participant(h,"PBFallback",3,3);
        var primary=companion(h,owner,Signature.ELDER_GUARDIAN,1);
        var backup=companion(h,owner,Signature.ENDER_DRAGON,3);
        var data=PlayerCodexData.of(owner);
        data.select(primary);
        tickOwner(owner,20);
        h.assertTrue(owner.hasEffect(MobEffects.WATER_BREATHING) && !owner.hasEffect(MobEffects.SLOW_FALLING),
            "preferred pet should be the only passive source");
        owner.removeEffect(MobEffects.WATER_BREATHING);
        primary.setOrderedToSit(true);
        tickOwner(owner,40);
        h.assertTrue(Network.following(owner,data,24)==backup && owner.hasEffect(MobEffects.SLOW_FALLING)
            && !owner.hasEffect(MobEffects.WATER_BREATHING),"passive should follow HUD and ultimate fallback");
        h.assertTrue(primary.getUUID().equals(data.preferredPet),"fallback must not overwrite preference");
        owner.discard();
        h.succeed();
    }

    // The standalone server has only vanilla boss IDs. Apply the optional signature to a real
    // owned companion for these synchronous event checks without changing the server roster.
    private static void applyStyle(PocketBossEntity pet,Signature style) {
        pet.preview(BossDefinition.create("minecraft",pet.bossId(),style.key(),30,4,3,.32,0));
    }

    @GameTest(template="ritual_test")
    public static void frostWalker(GameTestHelper h) {
        var owner=participant(h,"PBIce",3,3);
        var pet=companion(h,owner,Signature.WARDEN,1);
        var data=PlayerCodexData.of(owner);
        data.select(pet);
        applyStyle(pet,Signature.FROSTMAW);
        var beside=new BlockPos(4,1,3);
        h.setBlock(beside,Blocks.WATER);
        owner.setOnGround(true);
        data.cosmeticsOnly=true;
        tickOwner(owner,2);
        h.assertBlockPresent(Blocks.WATER,beside);
        data.cosmeticsOnly=false;
        pet.setOrderedToSit(true);
        tickOwner(owner,4);
        h.assertBlockPresent(Blocks.WATER,beside);
        pet.setOrderedToSit(false);
        owner.setOnGround(false);
        tickOwner(owner,6);
        h.assertBlockPresent(Blocks.WATER,beside);
        owner.setOnGround(true);
        tickOwner(owner,7);
        h.assertBlockPresent(Blocks.WATER,beside);

        h.setBlock(3,1,3,Blocks.WATER);
        h.setBlock(5,1,3,Blocks.WATER);
        h.setBlock(5,1,4,Blocks.WATER); // Outside the circle.
        h.setBlock(2,1,3,Blocks.WATER);
        h.setBlock(2,2,3,Blocks.STONE);
        h.setBlock(3,1,4,Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL,3));
        tickOwner(owner,8);
        h.assertBlockPresent(Blocks.FROSTED_ICE,3,1,3);
        h.assertBlockPresent(Blocks.FROSTED_ICE,beside);
        h.assertBlockPresent(Blocks.FROSTED_ICE,5,1,3);
        h.assertBlockPresent(Blocks.WATER,5,1,4);
        h.assertBlockPresent(Blocks.WATER,2,1,3);
        h.assertBlockPresent(Blocks.WATER,3,1,4);
        h.assertTrue(h.getLevel().getBlockTicks().hasScheduledTick(h.absolutePos(beside),Blocks.FROSTED_ICE),
            "frosted ice needs a natural melt tick");
        int tick=10;
        for (var style:new Signature[]{Signature.YETI,Signature.ALPHA_YETI,Signature.SNOW_QUEEN}) {
            applyStyle(pet,style);
            h.setBlock(beside,Blocks.WATER);
            tickOwner(owner,tick);
            h.assertBlockPresent(Blocks.FROSTED_ICE,beside);
            tick+=2;
        }
        owner.discard();
        h.succeed();
    }

    @GameTest(template="ritual_test")
    public static void blazingStrikes(GameTestHelper h) {
        var owner=participant(h,"PBFire",3,3);
        var pet=companion(h,owner,Signature.WARDEN,1);
        var data=PlayerCodexData.of(owner);
        data.select(pet);
        applyStyle(pet,Signature.IGNIS);
        var enemy=h.spawn(EntityType.HUSK,3,2,4);
        enemy.setNoAi(true);
        var sources=h.getLevel().damageSources();
        var melee=sources.playerAttack(owner);
        data.cosmeticsOnly=true;
        h.assertTrue(enemy.hurt(melee,1) && !enemy.isOnFire(),"cosmetic pet ignited target");
        data.cosmeticsOnly=false;
        pet.setOrderedToSit(true);
        enemy.invulnerableTime=0;
        h.assertTrue(enemy.hurt(melee,1) && !enemy.isOnFire(),"sitting pet ignited target");
        pet.setOrderedToSit(false);
        enemy.invulnerableTime=0;
        var projectile=EntityType.SNOWBALL.create(h.getLevel());
        h.assertTrue(enemy.hurt(sources.thrown(projectile,owner),1) && !enemy.isOnFire(),"indirect hit ignited target");
        var ally=companion(h,owner,Signature.ENDER_DRAGON,5);
        h.assertTrue(ally.hurt(melee,1) && !ally.isOnFire(),"tamed pet ignited");
        for (var style:new Signature[]{Signature.IGNIS,Signature.INFERNAL_DRAGON,Signature.HYDRA,Signature.NETHERITE_MONSTROSITY}) {
            applyStyle(pet,style);
            enemy.invulnerableTime=0;
            h.assertTrue(enemy.hurt(melee,1) && enemy.getRemainingFireTicks()==60,"expected 3s of fire from "+style);
            enemy.clearFire();
        }
        owner.discard();
        h.succeed();
    }

    @GameTest(template="ritual_test")
    @SuppressWarnings("removal") // 1.21.1 provides the connected mock player needed for vanilla advancements.
    public static void cooperativeDrop(GameTestHelper h) {
        var level=h.getLevel();
        var killer=participant(h,"PBKill",1,1);
        var helper=h.makeMockServerPlayerInLevel();
        helper.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,2,1))));
        var spectator=participant(h,"PBWatch",5,1);
        var enemy=h.spawn(EntityType.ELDER_GUARDIAN,3,2,4);
        enemy.setNoAi(true);
        enemy.hurt(level.damageSources().playerAttack(helper),4);
        enemy.invulnerableTime=0;
        enemy.hurt(level.damageSources().playerAttack(killer),500);
        var eggs=h.getEntities(EntityType.ITEM).stream().filter(e -> e.getItem().is(ModMindEntry.EGG.get())).toList();
        h.assertTrue(eggs.size()==2,"first egg per contributor");
        var id=Signature.ELDER_GUARDIAN.entity;
        h.assertTrue(PlayerCodexData.of(helper).unlockedBosses.contains(id),"assistant unlock");
        h.assertTrue(PlayerCodexData.of(killer).killCounts.getOrDefault(id,0)==1,"killer codex");
        h.assertTrue(!PlayerCodexData.of(spectator).firstKillEggGranted.contains(id),"spectator rewarded");
        var advancement=level.getServer().getAdvancements().get(ModMindEntry.id("collect/elder_guardian"));
        h.assertTrue(advancement!=null && helper.getAdvancements().getOrStartProgress(advancement).isDone(),"advancement");
        helper.discard(); killer.discard(); spectator.discard();
        h.succeed();
    }

    @GameTest(template="ritual_test")
    public static void primaryAndUltimate(GameTestHelper h) {
        var level=h.getLevel();
        var owner=participant(h,"PBCast",3,1);
        owner.setYRot(0);
        owner.setXRot(0);
        for(int i=1;i<=5;i++) for(int j=1;j<=5;j++) h.setBlock(i,1,j,Blocks.STONE);
        var snapshot=PetSnapshotComponent.fresh(Signature.WARDEN.entity,owner.getUUID(),Signature.WARDEN.color);
        var pet=PocketBossEntity.spawn(level,Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1,2,1))),snapshot,null);
        var other=PocketBossEntity.spawn(level,Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(4,2,1))),snapshot,null);
        var data=PlayerCodexData.of(owner);
        data.select(pet);
        h.assertTrue(Network.following(owner,data,16)==pet,"primary identity");
        h.assertTrue(!pet.canAttack(owner) && !pet.canAttack(other),"ally filtering");
        var enemy=h.spawn(EntityType.HUSK,3,2,4);
        enemy.setNoAi(true);
        float hp=enemy.getHealth();
        data.cosmeticsOnly=true;
        Skills.use(pet,owner,PetSkillSlot.ULTIMATE_PRIMARY);
        h.assertTrue(pet.cooldown()==0,"cosmetics cast");
        data.cosmeticsOnly=false;
        Skills.use(pet,owner,PetSkillSlot.ULTIMATE_PRIMARY);
        h.assertTrue(pet.cooldown()==pet.maxCooldown(),"cooldown");
        h.runAfterDelay(19,() -> {
            h.assertTrue(enemy.getHealth()<hp && pet.progression().totalDamageDealt()>0,"sonic beam");
            h.assertTrue(other.getHealth()==other.getMaxHealth(),"ally damage");
            pet.setOrderedToSit(true);
            h.assertTrue(Network.following(owner,data,24)==other,"sitting fallback");
            owner.discard();
            h.succeed();
        });
    }

    @GameTest(template="ritual_test",timeoutTicks=64)
    public static void ultimateVfxLifecycle(GameTestHelper h) {
        var owner=participant(h,"PBVfx",3,1);
        owner.setYRot(0);
        owner.setXRot(0);
        var pet=companion(h,owner,Signature.WARDEN,1);
        PlayerCodexData.of(owner).select(pet);
        h.setBlock(3,3,4,Blocks.STONE);
        var origin=owner.getEyePosition();
        var type=ModMindEntry.SKILL_VFX.get();
        Network.castUltimate(owner);
        owner.setYRot(90);
        Network.castUltimate(owner); // Cooldown must suppress a second effect.
        h.assertTrue(h.getEntities(type).isEmpty(),"VFX before wind-up");
        h.runAfterDelay(8,() -> {
            var effects=h.getEntities(type);
            h.assertTrue(effects.size()==1,"expected one cast entity, got "+effects.size());
            var fx=effects.getFirst();
            var target=origin.add(0,0,2.5);
            h.assertTrue(fx.style()==Signature.WARDEN && fx.position().distanceTo(origin)<.001
                && fx.localPath().end().add(origin).distanceTo(target)<.001,"cast origin or clipped aim drifted");
            h.assertTrue(!fx.isPickable() && !fx.isPushable() && !fx.save(new CompoundTag())
                && fx.getBoundingBoxForCulling().contains(target.add(0,12,0))
                && fx.shouldRenderAtSqrDistance(64*64),"collision, persistence or culling");
            int remaining=fx.duration()-fx.tickCount;
            h.assertTrue(fx.duration()==VfxProfile.of(Signature.WARDEN).duration() && remaining>16,"bad lifetime");
            h.runAfterDelay(remaining-1,() -> {
                h.assertTrue(fx.tickCount==fx.duration()-1 && fx.isAlive()
                    && h.getEntities(type).equals(List.of(fx)),"early disappearance or duplicate");
            });
            h.runAfterDelay(remaining,() -> {
                h.assertTrue(fx.isRemoved() && h.getLevel().getEntity(fx.getUUID())==null
                    && h.getEntities(type).isEmpty(),"skill_vfx leaked after its final tick");
                owner.discard();
                h.succeed();
            });
        });
    }

    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;

    @GameTest(template="ritual_test")
    public static void discardedCoresBehaveLikeItems(GameTestHelper h) {
        var level=h.getLevel();
        var owner=participant(h,"PBDiscard",3,3);
        var def=BossRegistry.active().get(Signature.ENDER_DRAGON.entity);
        var stack=BossPetEggItem.make(def,owner.getUUID(),true);
        owner.setItemInHand(HAND,stack.copy());
        h.assertTrue(owner.drop(false) && owner.getMainHandItem().isEmpty(),"Q should drop one core");
        var drop=h.getEntities(EntityType.ITEM).getFirst();
        drop.tick();
        h.assertTrue(drop.getItem().is(ModMindEntry.CORE.get()) && !drop.isInvulnerable()
            && !drop.fireImmune() && drop.getAge()==1,"core protection or unlimited lifetime");
        h.assertTrue(drop.hurt(level.damageSources().inFire(),10) && drop.isRemoved(),"fire did not destroy core");

        int floor=level.getMinBuildHeight();
        var falling=new ItemEntity(level,owner.getX(),floor-1,owner.getZ(),stack);
        level.addFreshEntity(falling);
        falling.tick();
        h.assertTrue(!falling.isRemoved() && falling.getY()<floor && falling.getAge()==1,"teleported out of void");
        falling.setPos(owner.getX(),floor-66,owner.getZ());
        falling.tick();
        h.assertTrue(falling.isRemoved() && !owner.getInventory().contains(s -> s.is(ModMindEntry.CORE.get())),
            "discarded core should be lost below the void");
        owner.discard();
        h.succeed();
    }

    private static UseOnContext ground(GameTestHelper h,ServerPlayer owner) {
        var block=h.absolutePos(new BlockPos(3,1,3));
        var hit=new BlockHitResult(Vec3.atBottomCenterOf(block.above()),Direction.UP,block,false);
        return new UseOnContext(owner,HAND,hit);
    }

    private static PocketBossEntity place(GameTestHelper h,ServerPlayer owner,ItemStack core) {
        h.setBlock(3,1,3,Blocks.STONE);
        owner.setItemInHand(HAND,core);
        owner.setYRot(73);
        h.assertTrue(ModMindEntry.CORE.get().useOn(ground(h,owner)).consumesAction() && core.isEmpty(),
            "ground placement did not consume one item");
        var pets=h.getEntities(ModMindEntry.PET.get());
        h.assertTrue(pets.size()==1,"expected a single placed companion");
        var body=pets.getFirst();
        var spot=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,2,3)));
        h.assertTrue(body.position().equals(spot) && body.getYRot()==73 && body.isOwnedBy(owner)
            && body.state()==PocketBossEntity.DOWNED && body.reviveTicks()==0,"position, owner, yaw or downed state");
        return body;
    }

    private static PocketBossEntity reload(GameTestHelper h,PocketBossEntity pet) {
        var tag=new CompoundTag();
        h.assertTrue(pet.save(tag) && tag.getInt("State")==pet.state() && tag.getInt("ReviveTicks")==pet.reviveTicks(),
            "missing recovery NBT");
        var snapshot=pet.snapshot();
        pet.discard();
        var loaded=(PocketBossEntity)EntityType.create(tag,h.getLevel()).orElseThrow();
        h.assertTrue(h.getLevel().addFreshEntity(loaded) && loaded.state()==pet.state()
            && loaded.reviveTicks()==pet.reviveTicks() && snapshot.equals(loaded.snapshot()),"entity reload");
        return loaded;
    }

    private static void assertInactive(GameTestHelper h,ServerPlayer owner,PocketBossEntity pet) {
        var data=PlayerCodexData.of(owner);
        data.select(pet);
        h.assertTrue(!pet.isOrderedToSit() && pet.isNoAi() && pet.isNoGravity() && !pet.isPushable()
            && pet.getTarget()==null && pet.getDeltaMovement().equals(Vec3.ZERO),"body moved or AI active");
        h.assertTrue(Network.following(owner,data,16)==null && Network.following(owner,data,24)==null,
            "body selected for passive, HUD or ultimate");
        var before=pet.snapshot();
        tickOwner(owner,20);
        Skills.use(pet,owner,PetSkillSlot.PASSIVE);
        Skills.use(pet,owner,PetSkillSlot.ULTIMATE_PRIMARY);
        h.assertTrue(!owner.hasEffect(MobEffects.SLOW_FALLING) && before.equals(pet.snapshot()),"skill activated");
        var sources=h.getLevel().damageSources();
        h.assertTrue(!pet.hurt(sources.playerAttack(owner),100) && !pet.hurt(sources.inFire(),100)
            && !pet.isInvulnerableTo(sources.genericKill()) && !pet.isInvulnerableTo(sources.fellOutOfWorld()),
            "incorrect damage immunity");
    }

    @GameTest(template="ritual_test")
    public static void packAndReplaceKnockedOutPet(GameTestHelper h) {
        var owner=participant(h,"PBPickup",1,1);
        var other=participant(h,"PBOther",5,5);
        var relic=new ItemStack(Items.DIAMOND);
        relic.set(DataComponents.CUSTOM_NAME,Component.literal("Comet"));
        var saved=new PetSnapshotComponent(Signature.ENDER_DRAGON.entity,Optional.of(owner.getUUID()),
            Optional.of(Component.literal("Moon")),PetProgressionData.NEW.addExperience(155).recordHit(32,true),
            PetEquipmentInventory.EMPTY.with(PetEquipmentSlot.AURA_RELIC,relic),91,false,0xAADDFF,Optional.of(UUID.randomUUID()));
        var core=new ItemStack(ModMindEntry.CORE.get());
        core.set(ModMindEntry.SNAPSHOT.get(),saved);
        h.setBlock(3,1,3,Blocks.STONE);
        h.setBlock(3,2,3,Blocks.STONE);
        owner.setItemInHand(HAND,core);
        h.assertTrue(!ModMindEntry.CORE.get().useOn(ground(h,owner)).consumesAction() && core.getCount()==1,
            "blocked placement consumed item");
        h.setBlock(3,2,3,Blocks.AIR);
        var pet=reload(h,place(h,owner,core));
        assertInactive(h,owner,pet);
        other.setShiftKeyDown(true);
        other.interactOn(pet,HAND);
        owner.setItemInHand(HAND,new ItemStack(Items.COOKED_BEEF));
        owner.interactOn(pet,HAND);
        h.assertTrue(!pet.isRemoved() && owner.getMainHandItem().getCount()==1 && saved.equals(pet.snapshot()),
            "non-owner pickup or accidental feeding");
        owner.setItemInHand(HAND,ItemStack.EMPTY);
        var pos=pet.position();
        pet.setDeltaMovement(1,1,1);
        pet.move(MoverType.PISTON,new Vec3(.5,0,0));
        h.runAfterDelay(22,() -> {
            h.assertTrue(pet.position().equals(pos) && saved.equals(pet.snapshot()),"downed drift or cooldown changed");
            owner.setShiftKeyDown(true);
            owner.interactOn(pet,HAND);
            var packed=owner.getInventory().items.stream().filter(s -> s.is(ModMindEntry.CORE.get())).toList();
            h.assertTrue(pet.isRemoved() && packed.size()==1 && saved.equals(packed.getFirst().get(ModMindEntry.SNAPSHOT.get())),
                "sneak pickup did not preserve the entire component");
            var body=place(h,owner,packed.getFirst());
            for (int i=0;i<owner.getInventory().items.size();i++)
                owner.getInventory().setItem(i,new ItemStack(Items.STONE,64));
            owner.interactOn(body,HAND);
            var drops=h.getEntities(EntityType.ITEM);
            h.assertTrue(body.isRemoved() && drops.size()==1 && drops.getFirst().distanceToSqr(owner)<.1
                && saved.equals(drops.getFirst().getItem().get(ModMindEntry.SNAPSHOT.get())),"full inventory fallback");
            owner.discard();
            other.discard();
            h.succeed();
        });
    }

    @GameTest(template="ritual_test",timeoutTicks=100)
    public static void sittingPetWakesFollowing(GameTestHelper h) {
        var owner=participant(h,"PBSitting",5,5);
        var pet=companion(h,owner,Signature.WARDEN,1);
        pet.setOrderedToSit(true);
        pet.setInSittingPose(true);
        var saved=pet.snapshot();
        pet.kill();
        var drop=h.getEntities(EntityType.ITEM).getFirst();
        var core=drop.getItem().copy();
        drop.discard();
        var body=place(h,owner,core);
        h.assertTrue(saved.equals(body.snapshot()) && body.isOrderedToSit(),"lost sitting flag before revival");
        owner.setItemInHand(HAND,ItemStack.EMPTY);
        owner.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.GOLDEN_APPLE));
        owner.interactOn(body,HAND);
        h.assertTrue(owner.getOffhandItem().isEmpty() && body.state()==PocketBossEntity.REVIVING,"offhand catalyst");
        h.runAfterDelay(70,() -> {
            h.assertTrue(body.isAwake() && !body.isOrderedToSit() && !body.isInSittingPose()
                && body.getUUID().equals(saved.identity().orElseThrow())
                && Network.following(owner,PlayerCodexData.of(owner),24)==body,"sitting pet did not resume following");
            owner.discard();
            h.succeed();
        });
    }

    @GameTest(template="ritual_test",timeoutTicks=110)
    public static void revivalPreservesIdentity(GameTestHelper h) {
        var level=h.getLevel();
        h.assertTrue(BossRegistry.active().size()==4,"standalone roster should have four entries");
        var owner=participant(h,"PBTester",5,5);
        h.setBlock(3,1,3,Blocks.STONE);
        var egg=BossPetEggItem.make(BossRegistry.active().get(Signature.ENDER_DRAGON.entity),null,false);
        owner.setItemInHand(HAND,egg);
        h.assertTrue(ModMindEntry.EGG.get().useOn(ground(h,owner)).consumesAction(),"egg use");
        var pet=h.getEntities(ModMindEntry.PET.get()).getFirst();
        h.assertTrue(pet.isOwnedBy(owner) && pet.isTame(),"tame owner");
        owner.setItemInHand(HAND,new ItemStack(Items.COOKED_BEEF));
        pet.setHealth(10);
        owner.interactOn(pet,HAND);
        h.assertTrue(pet.getHealth()>10 && pet.xp()>0 && pet.affection()>0,"feeding");
        owner.setItemInHand(HAND,ItemStack.EMPTY);
        owner.interactOn(pet,HAND);
        h.assertTrue(pet.isOrderedToSit() && !pet.canAttack(owner),"sit and friendly fire");
        owner.interactOn(pet,HAND);
        pet.setCustomName(Component.literal("Echo"));
        pet.equip(PetEquipmentSlot.AURA_RELIC,new ItemStack(Items.DIAMOND));
        pet.cooldown(136);
        var saved=pet.snapshot();
        reload(h,pet).hurt(level.damageSources().genericKill(),Float.MAX_VALUE);
        var cores=h.getEntities(EntityType.ITEM).stream().filter(item -> item.getItem().is(ModMindEntry.CORE.get())).toList();
        h.assertTrue(cores.size()==1 && !cores.getFirst().isInvulnerable() && !cores.getFirst().fireImmune(),
            "downing must create one ordinary drop");
        var item=cores.getFirst();
        h.assertTrue(saved.equals(item.getItem().get(ModMindEntry.SNAPSHOT.get())),"death snapshot");
        var core=item.getItem().copy();
        item.discard();
        var body=place(h,owner,core);
        assertInactive(h,owner,body);
        var apples=new ItemStack(Items.GOLDEN_APPLE,2);
        owner.setItemInHand(HAND,apples);
        owner.interactOn(body,HAND);
        owner.interactOn(body,HAND);
        owner.setShiftKeyDown(true);
        owner.interactOn(body,HAND);
        owner.setShiftKeyDown(false);
        h.assertTrue(apples.getCount()==1 && !body.isRemoved() && body.state()==PocketBossEntity.REVIVING
            && body.reviveTicks()==70 && saved.equals(body.snapshot()),"catalyst must be paid exactly once");
        assertInactive(h,owner,body);
        var id=body.getUUID();
        h.runAfterDelay(35,() -> {
            h.assertTrue(body.reviveTicks()==35 && saved.equals(body.snapshot()),"incorrect halfway state");
            var loaded=reload(h,body);
            assertInactive(h,owner,loaded);
        });
        h.runAfterDelay(69,() -> {
            var loaded=(PocketBossEntity)level.getEntity(id);
            h.assertTrue(loaded!=null && loaded.state()==PocketBossEntity.REVIVING && loaded.reviveTicks()==1,
                "early wake or timer reset");
        });
        h.runAfterDelay(70,() -> {
            var awake=(PocketBossEntity)level.getEntity(id);
            h.assertTrue(awake!=null && awake.isAwake() && awake.reviveTicks()==0 && !awake.isNoAi()
                && !awake.isNoGravity() && !awake.isOrderedToSit() && !awake.isInSittingPose(),"failed to wake on tick 70");
            h.assertTrue(awake.getHealth()==awake.getMaxHealth() && saved.equals(awake.snapshot()),
                "HP, UUID, owner, name, progression, equipment, tint or cooldown changed");
            h.assertTrue(Network.following(owner,PlayerCodexData.of(owner),24)==awake,"revived pet not following");
            owner.discard();
            h.succeed();
        });
    }
}
