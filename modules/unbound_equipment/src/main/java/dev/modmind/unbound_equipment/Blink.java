package dev.modmind.unbound_equipment;

import dev.modmind.unbound_equipment.compat.unbound.Integration;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

final class Blink {
    private static boolean safe(ServerPlayer p,Vec3 to){
        var level=p.serverLevel();
        var pos=BlockPos.containing(to);
        var floor=pos.below();
        var box=p.getBoundingBox().move(to.subtract(p.position()));
        if(!level.hasChunksAt(pos.offset(-1,-1,-1),pos.offset(1,2,1)) || !level.getWorldBorder().isWithinBounds(box)
            || level.isOutsideBuildHeight(floor) || level.isOutsideBuildHeight(pos.above())
            || !level.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP)
            || !level.noCollision(p,box) || level.containsAnyLiquid(box)) return false;
        for(var b:BlockPos.betweenClosed(floor,pos.above())){
            var s=level.getBlockState(b);
            if(s.is(Blocks.MAGMA_BLOCK)||s.is(Blocks.CAMPFIRE)||s.is(Blocks.SOUL_CAMPFIRE)||s.is(Blocks.CACTUS)
                ||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.SWEET_BERRY_BUSH)||s.is(net.minecraft.tags.BlockTags.FIRE)) return false;
        }
        return level.clip(new ClipContext(p.getEyePosition(),to.add(0,p.getEyeHeight(),0),
            ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
    }
    private static Vec3 target(ServerPlayer p,int d,int y){
        var v=p.position().add(p.getLookAngle().scale(d));
        return new Vec3(v.x,Math.round(v.y)+y,v.z);
    }
    static void run(ServerPlayer p){
        var hit=Landing.first((d,y)->safe(p,target(p,d,y)));
        if(hit==null || (!Modules.armor(Modules.chest(p)) && !Integration.spend(p,40))) return;
        var from=p.position();
        var to=target(p,hit.distance(),hit.offset());
        p.teleportTo(to.x,to.y,to.z);
        p.resetFallDistance();
        for(int i=0;i<=20;i++){
            var v=from.lerp(to,i/20d);
            p.serverLevel().sendParticles(ParticleTypes.END_ROD,v.x,v.y+1,v.z,2,0.07,0.15,0.07,0.01);
        }
        p.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME,to.x,to.y+0.9,to.z,14,0.3,0.5,0.3,0.025);
        p.serverLevel().sendParticles(ParticleTypes.WAX_ON,to.x,to.y+0.9,to.z,8,0.35,0.45,0.35,0.02);
        p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.ENDERMAN_TELEPORT,SoundSource.PLAYERS,0.6f,1.4f);
    }
}
