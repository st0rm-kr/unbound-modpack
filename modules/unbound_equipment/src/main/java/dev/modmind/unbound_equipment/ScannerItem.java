package dev.modmind.unbound_equipment;

import dev.modmind.unbound_equipment.compat.unbound.Integration;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.ArrayList;

public final class ScannerItem extends Item {
    private static final TagKey<Block> TARGETS=TagKey.create(Registries.BLOCK,ModMindEntry.id("sonar_targets"));
    public ScannerItem(){super(new Properties().stacksTo(1));}
    public boolean isBarVisible(ItemStack stack){return true;}
    public int getBarWidth(ItemStack stack){return 13*Power.of(stack).getEnergyStored()/Power.TOOL;}
    public int getBarColor(ItemStack stack){return 0x4ce0f5;}
    public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(player instanceof ServerPlayer p){
            if(!Power.of(stack).spend(1000)) return InteractionResultHolder.fail(stack);
            p.getCooldowns().addCooldown(this,60);
            var targets=new ArrayList<BlockPos>();
            var center=p.blockPosition();
            for(var pos:BlockPos.withinManhattan(center,12,12,12)){
                if(pos.distSqr(center)>144 || !level.hasChunkAt(pos)) continue;
                var state=level.getBlockState(pos);
                if(!state.is(TARGETS)) continue;
                if(targets.stream().noneMatch(v->v.distSqr(pos)<9)) targets.add(pos.immutable());
                if(targets.size()==12) break;
            }
            targets.sort(java.util.Comparator.comparingDouble(center::distSqr));
            PacketDistributor.sendToPlayer(p,Integration.scan(p,targets));
            level.playSound(null,center,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,1,0.7f);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
