package dev.modmind.pocketbosses;

import java.util.*;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import dev.modmind.pocketbosses.api.PetSkillSlot;
import static net.minecraft.commands.Commands.*;

@EventBusSubscriber(modid=ModMindEntry.MOD_ID)
public final class Gameplay {
    private static final Map<LivingEntity,Set<UUID>> PARTICIPANTS=new WeakHashMap<>();
    @SubscribeEvent public static void reload(AddReloadListenerEvent e) { e.addListener(new BossRegistry()); }
    @SubscribeEvent public static void start(ServerStartedEvent e) { BossRegistry.refresh(); }
    @SubscribeEvent public static void sync(OnDatapackSyncEvent e) {
        if (e.getPlayer()==null || BossRegistry.active().isEmpty()) BossRegistry.refresh();
        e.getRelevantPlayers().forEach(Network::sync);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e) { PARTICIPANTS.clear(); }
    // Mob.interact handles name tags and spawn eggs before mobInteract. A resting
    // companion must keep its name and only accept pickup or the configured catalyst.
    @SubscribeEvent public static void recoveryInteraction(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget() instanceof PocketBossEntity pet && !pet.isAwake()) {
            e.setCancellationResult(pet.mobInteract(e.getEntity(),e.getHand()));
            e.setCanceled(true);
        }
    }
    private static PocketBossEntity activePet(ServerPlayer owner) {
        var data=PlayerCodexData.of(owner);
        return data.cosmeticsOnly ? null : Network.following(owner,data,16);
    }
    @SubscribeEvent public static void passive(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.tickCount%2!=0) return;
        boolean refresh=p.tickCount%20==0;
        boolean grounded=p.onGround() && !p.isSpectator();
        if (!refresh && !grounded) return;
        var pet=activePet(p);
        if (pet==null) return;
        if (grounded && pet.style().freezesWater()) freezeWater(p);
        if (refresh) Skills.use(pet,p,PetSkillSlot.PASSIVE);
    }
    private static void freezeWater(ServerPlayer owner) {
        var level=owner.serverLevel();
        var center=owner.blockPosition().below();
        var ice=Blocks.FROSTED_ICE.defaultBlockState();
        for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) {
            if (x*x+z*z>4) continue;
            var pos=center.offset(x,0,z);
            var state=level.getBlockState(pos);
            if (!state.is(Blocks.WATER) || !state.getFluidState().isSource() || !level.isEmptyBlock(pos.above())
                    || !level.isUnobstructed(ice,pos,CollisionContext.empty())) continue;
            if (level.setBlockAndUpdate(pos,ice)) {
                level.scheduleTick(pos,Blocks.FROSTED_ICE,Mth.nextInt(level.random,60,120));
                level.sendParticles(ParticleTypes.SNOWFLAKE,pos.getX()+.5,pos.getY()+1.08,pos.getZ()+.5,2,.2,.04,.2,.01);
            }
        }
    }
    private static ServerPlayer player(Entity e) {
        if (e instanceof ServerPlayer p) return p;
        if (e instanceof PocketBossEntity pet && pet.getOwner() instanceof ServerPlayer p) return p;
        return null;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void damage(LivingIncomingDamageEvent e) {
        var victim=e.getEntity();
        var p=player(e.getSource().getEntity());
        if (p!=null && e.getAmount()>0 && BossRegistry.active().containsKey(EntityType.getKey(victim.getType())))
            PARTICIPANTS.computeIfAbsent(victim,k -> new HashSet<>()).add(p.getUUID());
    }
    @SubscribeEvent public static void blazingStrike(LivingDamageEvent.Post e) {
        var source=e.getSource();
        if (e.getNewDamage()<=0 || !(source.getDirectEntity() instanceof ServerPlayer owner)
                || !source.is(DamageTypeTags.IS_PLAYER_ATTACK) || !owner.isAlive() || owner.isSpectator()) return;
        var pet=activePet(owner);
        var victim=e.getEntity();
        if (pet==null || !pet.style().ignitesOnHit() || !pet.canAttack(victim)) return;
        victim.igniteForSeconds(3);
        owner.serverLevel().sendParticles(ParticleTypes.FLAME,victim.getX(),victim.getY(.5),victim.getZ(),
            6,victim.getBbWidth()*.35,victim.getBbHeight()*.22,victim.getBbWidth()*.35,.02);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e) {
        var victim=e.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        var d=BossRegistry.active().get(EntityType.getKey(victim.getType()));
        if (d==null) return;
        var killer=player(e.getSource().getEntity());
        if (killer==null) killer=player(victim.getKillCredit());
        var participants=PARTICIPANTS.remove(victim);
        for (ServerPlayer p:level.players()) {
            if (p!=killer && (participants==null || !participants.contains(p.getUUID()) || victim.distanceToSqr(p)>48*48)) continue;
            var data=PlayerCodexData.of(p);
            if (data.reward(d.entityId(),p.getRandom().nextDouble(),Config.DROP.get())) {
                var egg=new ItemEntity(level,p.getX(),p.getY()+.5,p.getZ(),BossPetEggItem.make(d,null,false));
                egg.setTarget(p.getUUID());
                if (!level.addFreshEntity(egg)) p.getInventory().placeItemBackInInventory(egg.getItem());
            }
            grant(p,"root");
            if (d.entityId().equals(d.signature().entity)) grant(p,"collect/"+d.signature().key());
            Network.sync(p);
        }
    }
    private static void grant(ServerPlayer p,String key) {
        var holder=p.server.getAdvancements().get(ModMindEntry.id(key));
        if (holder!=null) p.getAdvancements().award(holder,"unlock");
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        var root=literal("pocketbosses").requires(s -> s.hasPermission(2));
        root.then(literal("active").executes(c -> {
            var all=BossRegistry.active().keySet();
            c.getSource().sendSuccess(() -> Component.literal(all.size()+" "+all),false);
            return all.size();
        }));
        for (var cmd:List.of("egg","core")) root.then(literal(cmd).then(argument("bossId",ResourceLocationArgument.id())
            .suggests((c,b) -> SharedSuggestionProvider.suggestResource(BossRegistry.active().keySet(),b))
            .executes(c -> {
                var p=c.getSource().getPlayerOrException();
                var id=ResourceLocationArgument.getId(c,"bossId");
                var entry=BossRegistry.active().get(id);
                if (entry==null) { c.getSource().sendFailure(Component.translatable("msg.pocketbosses.inactive",id.toString())); return 0; }
                boolean core=cmd.equals("core");
                p.getInventory().placeItemBackInInventory(BossPetEggItem.make(entry,core?p.getUUID():null,core));
                return 1;
            })));
        root.then(literal("unlock_all").executes(c -> {
            var p=c.getSource().getPlayerOrException();
            PlayerCodexData.of(p).unlockedBosses.addAll(BossRegistry.active().keySet());
            Network.sync(p);
            return 1;
        }));
        root.then(literal("reset_cd").executes(c -> {
            var p=c.getSource().getPlayerOrException();
            var pets=p.level().getEntitiesOfClass(PocketBossEntity.class,p.getBoundingBox().inflate(64),e -> e.isOwnedBy(p));
            pets.forEach(pet -> pet.cooldown(0));
            return pets.size();
        }));
        event.getDispatcher().register(root);
    }
}
