package dev.modmind.pocketbosses;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import com.mojang.serialization.*;
import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import dev.modmind.pocketbosses.api.*;

class PocketBossesTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }
    private static <T> T roundTrip(Codec<T> codec,T value) {
        var ops=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(NbtOps.INSTANCE);
        return codec.parse(ops,codec.encodeStart(ops,value).getOrThrow()).getOrThrow();
    }
    @Test void additiveActivationRequiresBothChecks() {
        var all=BossRegistry.BUILTINS;
        assertEquals(4,BossRegistry.select(all,m -> false,BuiltInRegistries.ENTITY_TYPE::containsKey).size());
        assertEquals(12,BossRegistry.select(all,"cataclysm"::equals,id -> true).size());
        assertEquals(12,BossRegistry.select(all,"twilightforest"::equals,id -> true).size());
        assertEquals(24,BossRegistry.select(all,m -> !m.equals("twilightforest"),id -> true).size());
        assertEquals(0,BossRegistry.select(all,m -> true,id -> false).size());
        assertEquals(31,BossRegistry.select(all,m -> true,id -> !id.equals(Signature.WARDEN.entity)).size());
    }
    @Test void everyBossHasTwoBoundLevelOneSkills() {
        var all=BossRegistry.BUILTINS;
        assertEquals(32,all.size());
        assertEquals(32,all.stream().map(BossDefinition::entityId).distinct().count());
        assertEquals(Map.of("minecraft",4L,"cataclysm",8L,"bosses_of_mass_destruction",4L,"mowziesmobs",3L,
            "block_factorys_bosses",5L,"twilightforest",8L),all.stream().collect(Collectors.groupingBy(BossDefinition::sourceModId,Collectors.counting())));
        var ids=new HashSet<ResourceLocation>();
        for (var d:all) {
            assertEquals(d,roundTrip(BossDefinition.CODEC,d));
            assertEquals(List.of(PetSkillSlot.PASSIVE,PetSkillSlot.ULTIMATE_PRIMARY),d.skills().stream().map(SkillUnlockSpec::slot).toList());
            for (var s:d.skills()) {
                assertTrue(ids.add(s.skillId()));
                assertEquals(1,s.requiredLevel());
                assertEquals(s.slot(),Skills.find(s.skillId()).slot());
            }
            assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(d.signature().sound),d.signature().sound.toString());
        }
    }
    @Test void onlyElementalCompanionsGrantWalkingOrMeleePassives() {
        var ice=EnumSet.of(Signature.FROSTMAW,Signature.YETI,Signature.ALPHA_YETI,Signature.SNOW_QUEEN);
        var fire=EnumSet.of(Signature.IGNIS,Signature.INFERNAL_DRAGON,Signature.HYDRA,Signature.NETHERITE_MONSTROSITY);
        for (var def:BossRegistry.BUILTINS) {
            var style=def.signature();
            assertEquals(ice.contains(style),style.freezesWater(),style.key());
            assertEquals(fire.contains(style),style.ignitesOnHit(),style.key());
        }
    }
    @Test void progressionAndLimits() {
        var p=PetProgressionData.NEW.addExperience(165).addAffection(200).unlockSkill(ModMindEntry.id("spark")).recordHit(12,true);
        assertEquals(3,p.level());
        assertEquals(15,p.experience());
        assertEquals(100,p.affection());
        assertEquals(50,p.addExperience(Integer.MAX_VALUE).level());
        assertEquals(p,roundTrip(PetProgressionData.CODEC,p));
    }
    @Test void equipmentAndSnapshotPreserveNamesAndComponents() {
        ItemStack item=new ItemStack(Items.DIAMOND);
        item.set(DataComponents.CUSTOM_NAME,Component.literal("Moon"));
        var gear=PetEquipmentInventory.EMPTY.with(PetEquipmentSlot.AURA_RELIC,item);
        item.shrink(1);
        assertEquals("Moon",gear.get(PetEquipmentSlot.AURA_RELIC).getHoverName().getString());
        assertEquals(gear,roundTrip(PetEquipmentInventory.CODEC,gear));
        var snap=new PetSnapshotComponent(Signature.WARDEN.entity,Optional.of(UUID.randomUUID()),Optional.of(Component.literal("月")),
            PetProgressionData.NEW.addExperience(86).recordHit(12,true).unlockSkill(ModMindEntry.id("spark")),
            gear,234,true,0x11ffaa,Optional.of(UUID.randomUUID()));
        assertEquals(snap,roundTrip(PetSnapshotComponent.CODEC,snap));
        var egg=PetSnapshotComponent.fresh(Signature.IGNIS.entity,null,0xff3300);
        assertEquals(egg,roundTrip(PetSnapshotComponent.CODEC,egg));
    }
    @Test void knockedOutItemIsOrdinaryLootWithAWholeSnapshot() {
        var owner=UUID.randomUUID();
        var core=BossPetEggItem.make(BossRegistry.BUILTINS.getFirst(),owner,true);
        var issued=core.get(ModMindEntry.SNAPSHOT.get());
        assertEquals(Optional.of(owner),issued.ownerUuid());
        assertTrue(issued.identity().isPresent());
        var saved=new PetSnapshotComponent(Signature.ENDER_DRAGON.entity,Optional.of(UUID.randomUUID()),
            Optional.of(Component.literal("Daybreak")),PetProgressionData.NEW.addExperience(150).addAffection(9),
            PetEquipmentInventory.EMPTY.with(PetEquipmentSlot.WEAPON_CORE,new ItemStack(Items.NETHERITE_SWORD)),
            37,true,0xA052FF,Optional.of(UUID.randomUUID()));
        core.set(ModMindEntry.SNAPSHOT.get(),saved);
        var copy=roundTrip(ItemStack.CODEC,core);
        assertTrue(copy.is(ModMindEntry.CORE.get()));
        assertEquals(1,copy.getMaxStackSize());
        assertFalse(copy.has(DataComponents.FIRE_RESISTANT));
        assertEquals(saved,copy.get(ModMindEntry.SNAPSHOT.get()));
    }
    @Test void revivalAnimationTracksSeventyTicksAndInterpolatesBetweenThem() {
        assertEquals(70,PocketBossEntity.REVIVE_DURATION);
        assertEquals(0f,Revival.progress(70,0));
        assertEquals(1f,Revival.progress(0,.5f));
        assertEquals(0f,Revival.lift(0),1e-5);
        assertEquals(1.25f,Revival.lift(1),1e-5);
        for (int tick=0;tick<70;tick++) {
            float t=Revival.progress(70-tick,.5f);
            assertEquals((tick+.5f)/70,t,1e-6);
            assertTrue(Revival.lift(t)>0 && Revival.lift(t)<1.31f);
            assertTrue(Revival.smooth(t)>Revival.smooth(Revival.progress(70-tick,0)));
        }
    }
    @Test void levelGearAndConfigAreAppliedOnce() {
        var stats=PetStatCalculator.calculate(new BossBaseStats(20,4,3,.3,500),11,new PetStatModifier(2,1,2,.8),
            new PetStatCalculator.Multipliers(2,1,1,1,.5));
        assertEquals(60,stats.maxHp(),.001);
        assertEquals(6.2,stats.attack(),.001);
        assertEquals(6,stats.armor(),.001);
        assertEquals(200,stats.ultimateCooldown());
    }
    @Test void datapackOverrideAndTaggedInference() {
        var json=com.google.gson.JsonParser.parseString("""
            {"sourceModId":"minecraft","entityId":"minecraft:warden","health":55.0}
            """);
        var entry=BossDefinition.CODEC.parse(JsonOps.INSTANCE,json).getOrThrow();
        assertEquals(Signature.WARDEN,entry.signature());
        var candidates=new ArrayList<>(BossRegistry.BUILTINS);
        candidates.add(entry);
        var filtered=BossRegistry.select(candidates,s -> false,id -> true);
        assertEquals(4,filtered.size());
        assertEquals(55,filtered.get(entry.entityId()).stats().maxHp());
        assertEquals(Signature.FROSTMAW,Signature.infer(ResourceLocation.parse("example:ice_spirit")));
    }
    @Test void clientboundBookRoundTripUsesTheRegistryCodec() {
        var data=new PlayerCodexData();
        data.reward(Signature.ENDER_DRAGON.entity,.7,0);
        data.preferredPet=UUID.randomUUID();
        data.cosmeticsOnly=true;
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY),
            net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        try {
            var codec=net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(Network.Book.CODEC);
            codec.encode(buffer,new Network.Book(BossRegistry.BUILTINS,data));
            var book=codec.decode(buffer);
            assertEquals(BossRegistry.BUILTINS,book.roster());
            assertEquals(data.killCounts,book.data().killCounts);
            assertEquals(data.preferredPet,book.data().preferredPet);
            assertTrue(book.data().cosmeticsOnly);
            assertEquals(0,buffer.readableBytes());
        } finally { buffer.release(); }
    }
    @Test void firstEggIsPerPlayerAndSurvivesDeathCopy() {
        var a=new PlayerCodexData();
        var id=Signature.WITHER.entity;
        assertTrue(a.reward(id,.99,0));
        a=roundTrip(PlayerCodexData.CODEC,a);
        assertFalse(a.reward(id,.15,.15));
        assertTrue(a.reward(id,.149,.15));
        assertTrue(new PlayerCodexData().reward(id,.99,0));
        assertEquals(3,a.killCounts.get(id));
    }
}
