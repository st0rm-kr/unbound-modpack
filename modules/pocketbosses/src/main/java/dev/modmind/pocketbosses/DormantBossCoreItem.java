package dev.modmind.pocketbosses;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

public final class DormantBossCoreItem extends Item {
    public DormantBossCoreItem(Properties p) { super(p); }

    static Item catalyst() {
        var id=ResourceLocation.tryParse(Config.COMMON.isLoaded() ? Config.CATALYST.get() : Config.CATALYST.getDefault());
        var item=id==null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        return item==Items.AIR ? Items.GOLDEN_APPLE : item;
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        var stack=ctx.getItemInHand();
        var snapshot=stack.get(ModMindEntry.SNAPSHOT.get());
        var player=ctx.getPlayer();
        if (player==null || snapshot==null || snapshot.ownerUuid().isEmpty()) return InteractionResult.FAIL;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;

        // The clicked surface can be partway up a block, e.g. a bottom slab.
        var clicked=ctx.getClickedPos();
        var support=ctx.getClickedFace()==Direction.UP ? clicked : clicked.relative(ctx.getClickedFace()).below();
        if (ctx.getClickedFace()==Direction.UP && level.getBlockState(support).canBeReplaced()) support=support.below();
        var shape=level.getBlockState(support).getCollisionShape(level,support);
        double height=shape.max(Direction.Axis.Y,.5,.5);
        if (Double.isFinite(height)) {
            var pos=Vec3.atBottomCenterOf(support).add(0,height,0);
            if (PocketBossEntity.placeDowned(level,pos,snapshot,player.getYRot())!=null) {
                // Creative useOn restores the old stack count. Detach the spent UUID-bearing item.
                stack.shrink(1);
                if (player.getAbilities().instabuild) player.setItemInHand(ctx.getHand(),stack.copy());
                return InteractionResult.CONSUME;
            }
        }
        player.displayClientMessage(Component.translatable("msg.pocketbosses.place_failed"),true);
        return InteractionResult.FAIL;
    }

    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
        BossPetEggItem.tooltip(stack,lines);
        lines.add(Component.translatable("tip.pocketbosses.place"));
        lines.add(Component.translatable("tip.pocketbosses.revive",catalyst().getDescription()));
        lines.add(Component.translatable("tip.pocketbosses.pickup"));
    }
}
