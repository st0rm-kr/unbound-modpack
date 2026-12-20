package dev.modmind.unbound_mega.orbit;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class IonStrike {
    private static boolean terrain(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.GRAVEL) || state.is(Blocks.SAND)
                || state.is(Blocks.END_STONE) || state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.RED_SAND);
    }
    static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && terrain(event.getPlacedBlock()))
            GlobalSupplyNetwork.get(level).protect(level,event.getPos(),true);
    }
    static void broken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && terrain(event.getState()))
            level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount()+1,() -> {
                if (level.hasChunkAt(event.getPos()) && level.getBlockState(event.getPos()).isAir())
                    GlobalSupplyNetwork.get(level).protect(level,event.getPos(),false);
            }));
    }
    public record Tier(int radius,int cost,int damage) {}
    public static final List<Tier> TIERS=List.of(new Tier(8,5_000_000,80),new Tier(16,25_000_000,200),new Tier(24,100_000_000,500));
    public static boolean natural(boolean allowed,boolean entity,boolean bedrock,float hardness) {
        return allowed && !entity && !bedrock && hardness >= 0;
    }
    private final BlockPos target;
    private final Tier tier;
    private final ServerLevel world;
    private final UUID owner;
    private final Map<net.minecraft.world.item.Item,List<ItemStack>> drops=new HashMap<>();
    private int cursor;
    IonStrike(ServerPlayer player,BlockPos target,Tier tier) {
        this.target=target;
        this.tier=tier;
        this.world=player.serverLevel();
        owner=player.getUUID();
        int radius=tier.radius;
        var box=new AABB(target.getX()-radius,world.getMinBuildHeight(),target.getZ()-radius,
                target.getX()+radius,world.getMaxBuildHeight(),target.getZ()+radius);
        for (var mob : world.getEntitiesOfClass(LivingEntity.class,box,entity -> !(entity instanceof Player))) {
            var damage=world.damageSources().genericKill();
            mob.invulnerableTime=0;
            mob.hurt(damage,tier.damage);
        }
    }
    private void collect(ItemStack stack) {
        var list=drops.computeIfAbsent(stack.getItem(),item -> new ArrayList<>());
        if (!list.isEmpty()) {
            var last=list.getLast();
            if (ItemStack.isSameItemSameComponents(last,stack)) {
                int move=Math.min(stack.getCount(),last.getMaxStackSize()-last.getCount());
                last.grow(move);
                stack.shrink(move);
            }
        }
        if (!stack.isEmpty()) list.add(stack);
    }
    boolean step() {
        var player=world.getServer().getPlayerList().getPlayer(owner);
        int width=tier.radius*2;
        int end=width*width*(world.getMaxBuildHeight()-1-target.getY());
        if (player==null || player.level()!=world || OrbitalJurisdiction.stage(world)<2) cursor=end;
        int budget=4096;
        while (budget-- > 0 && cursor<end) {
            int column=cursor%(width*width);
            var pos=new BlockPos(target.getX()+column%width-tier.radius,world.getMaxBuildHeight()-1-cursor/(width*width),target.getZ()+column/width-tier.radius);
            cursor++;
            if (!world.hasChunkAt(pos)) continue;
            var state=world.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) continue;
            boolean allowed=terrain(state) && !GlobalSupplyNetwork.get(world).protectedAt(world,pos);
            if (!natural(allowed,state.hasBlockEntity() || world.getBlockEntity(pos)!=null,state.is(Blocks.BEDROCK),state.getDestroySpeed(world,pos))
                    || !world.mayInteract(player,pos)) continue;
            var event=new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(world,pos,state,player);
            if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event).isCanceled() || world.getBlockState(pos)!=state) continue;
            var loot=Block.getDrops(state,world,pos,null,player,new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
            if (world.removeBlock(pos,false)) loot.forEach(this::collect);
            budget-=24;
        }
        if (cursor<end) return false;
        drops.values().forEach(list -> list.forEach(stack -> Block.popResource(world,target.above(),stack)));
        return true;
    }
}
