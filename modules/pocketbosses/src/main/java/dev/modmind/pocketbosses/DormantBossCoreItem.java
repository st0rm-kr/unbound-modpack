package dev.modmind.pocketbosses;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class DormantBossCoreItem extends Item {
    public DormantBossCoreItem(Properties p) { super(p); }
    public static void protect(ItemEntity entity) {
        entity.setInvulnerable(true);
        entity.setUnlimitedLifetime();
    }
    @Override public boolean canBeHurtBy(ItemStack stack,net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }
    @Override public boolean onEntityItemUpdate(ItemStack stack,ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        protect(entity);
        if (entity.getY() >= level.getMinBuildHeight()) return false;
        var snap = stack.get(ModMindEntry.SNAPSHOT.get());
        ServerPlayer owner = snap==null ? null : snap.ownerUuid().map(level.getServer().getPlayerList()::getPlayer).orElse(null);
        if (owner!=null && owner.getInventory().getFreeSlot()>=0 && owner.getInventory().add(stack)) {
            entity.discard();
            return true;
        }
        ServerLevel dest = owner==null?level.getServer().overworld():owner.serverLevel();
        Vec3 pos = owner==null?Vec3.atBottomCenterOf(dest.getSharedSpawnPos().above()):owner.position().add(0,.5,0);
        if (pos.y < dest.getMinBuildHeight()) pos = Vec3.atBottomCenterOf(dest.getSharedSpawnPos().above());
        if (dest==level) {
            entity.setPos(pos);
            entity.setDeltaMovement(Vec3.ZERO);
        } else {
            var returned = new ItemEntity(dest,pos.x,pos.y,pos.z,stack.copy());
            protect(returned);
            if (dest.addFreshEntity(returned)) entity.discard();
        }
        return true;
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
        BossPetEggItem.tooltip(stack,lines);
        lines.add(Component.translatable("tip.pocketbosses.revive"));
    }
}
