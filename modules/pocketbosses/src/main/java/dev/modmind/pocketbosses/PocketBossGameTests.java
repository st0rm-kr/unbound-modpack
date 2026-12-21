package dev.modmind.pocketbosses;

import java.util.UUID;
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
        var dropped=BossPetEggItem.make(BossRegistry.active().get(id),helper.getUUID(),true);
        var core=new net.minecraft.world.entity.item.ItemEntity(level,helper.getX(),level.getMinBuildHeight()-1,helper.getZ(),dropped);
        level.addFreshEntity(core);
        core.tick();
        h.assertTrue(core.isRemoved() && helper.getInventory().contains(s -> s.is(ModMindEntry.CORE.get())),"void return");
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

    @GameTest(template="ritual_test",timeoutTicks=150)
    public static void revivalPreservesIdentity(GameTestHelper h) {
        var level=h.getLevel();
        h.assertTrue(BossRegistry.active().size()==4,"standalone roster should have four entries");
        var owner=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"PBTester"));
        owner.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(5,2,5))));
        h.setBlock(5,1,5,Blocks.STONE);
        level.addNewPlayer(owner);
        var center=new BlockPos(3,1,3);
        h.setBlock(center,ModMindEntry.ALTAR.get());
        h.setBlock(1,1,1,Blocks.STONE);
        var egg=BossPetEggItem.make(BossRegistry.active().get(Signature.WARDEN.entity),null,false);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        owner.setItemInHand(hand,egg);
        var block=h.absolutePos(new BlockPos(1,1,1));
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(block),net.minecraft.core.Direction.UP,block,false);
        var use=new net.minecraft.world.item.context.UseOnContext(owner,hand,hit);
        h.assertTrue(ModMindEntry.EGG.get().useOn(use).consumesAction(),"egg use");
        var pet=h.getEntities(ModMindEntry.PET.get()).getFirst();
        h.assertTrue(pet.isOwnedBy(owner) && pet.isTame(),"tame owner");
        owner.setItemInHand(hand,new ItemStack(Items.COOKED_BEEF));
        pet.setHealth(10);
        pet.mobInteract(owner,hand);
        h.assertTrue(pet.getHealth()>10 && pet.xp()>0 && pet.affection()>0,"feeding");
        owner.setItemInHand(hand,ItemStack.EMPTY);
        pet.mobInteract(owner,hand);
        h.assertTrue(pet.isOrderedToSit() && !pet.canAttack(owner),"sit and friendly fire");
        pet.setCustomName(Component.literal("Echo"));
        pet.equip(PetEquipmentSlot.AURA_RELIC,new ItemStack(Items.DIAMOND));
        var saved=pet.snapshot();
        var tag=new net.minecraft.nbt.CompoundTag();
        pet.addAdditionalSaveData(tag);
        var reloaded=ModMindEntry.PET.get().create(level);
        reloaded.setUUID(pet.getUUID());
        reloaded.readAdditionalSaveData(tag);
        h.assertTrue(saved.equals(reloaded.snapshot()),"entity NBT");
        pet.hurt(level.damageSources().genericKill(),Float.MAX_VALUE);
        var cores=h.getEntities(EntityType.ITEM).stream().filter(item -> item.getItem().is(ModMindEntry.CORE.get())).toList();
        h.assertTrue(cores.size()==1 && cores.getFirst().isInvulnerable(),"downing must create exactly one protected core");
        var item=cores.getFirst();
        h.assertTrue(saved.equals(item.getItem().get(ModMindEntry.SNAPSHOT.get())),"core snapshot");
        RevivalAltarBlockEntity altar=h.getBlockEntity(center);
        h.assertTrue(altar.use(owner,item.getItem()),"mount");
        item.discard();
        var apple=new ItemStack(Items.GOLDEN_APPLE);
        h.assertTrue(altar.use(owner,apple) && apple.isEmpty() && altar.remaining()==100,"catalyst and timer");
        var mounted=altar.saveWithoutMetadata(level.registryAccess());
        altar.loadWithComponents(mounted,level.registryAccess());
        h.assertTrue(altar.remaining()==100 && saved.equals(altar.core().get(ModMindEntry.SNAPSHOT.get())),"mounted core NBT");
        h.runAfterDelay(95,() -> h.assertTrue(!altar.core().isEmpty() && h.getEntities(ModMindEntry.PET.get()).isEmpty(),"early revival"));
        h.runAfterDelay(103,() -> {
            var pets=h.getEntities(ModMindEntry.PET.get());
            h.assertTrue(altar.core().isEmpty() && pets.size()==1,"altar did not release one pet");
            h.assertTrue(saved.equals(pets.getFirst().snapshot()),"identity, name, equipment or progression changed");
            h.assertTrue(pets.getFirst().getHealth()==pets.getFirst().getMaxHealth(),"revived at less than full health");
            owner.discard();
            h.succeed();
        });
    }
}
