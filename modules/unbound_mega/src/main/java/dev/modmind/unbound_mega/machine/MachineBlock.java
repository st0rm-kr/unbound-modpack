package dev.modmind.unbound_mega.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

public final class MachineBlock extends Block implements EntityBlock {
    final Machines.Role role;

    MachineBlock(Machines.Role role) {
        super(Properties.of().strength(4, 12).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.role = role;
    }

    @Override protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        return net.minecraft.world.level.block.RenderShape.INVISIBLE;
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context,
            java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        lines.add(net.minecraft.network.chat.Component.translatable(getDescriptionId()+".tip"));
    }

    public Machines.Role role() { return role; }
    public boolean permitted(Level world,BlockPos cell) {
        return !Anchors.isAnchor(role) || world.isEmptyBlock(cell) && Anchors.allowed(world,role);
    }

    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        var world = ctx.getLevel();
        var base = ctx.getClickedPos();
        if (world instanceof ServerLevel server && !Anchors.allowed(server,role)) return null;
        if (Anchors.isAnchor(role) && (!world.isEmptyBlock(base) || !Footprint.visit(base,role,world::isEmptyBlock))) return null;
        int height = Footprint.height(role);
        if (height > 1 && world instanceof ServerLevel server && !Footprint.visit(base,role,p ->
                !world.isOutsideBuildHeight(p) && world.getWorldBorder().isWithinBounds(p)
                && world.hasChunkAt(p) && world.getBlockState(p).canBeReplaced() && world.getBlockEntity(p) == null
                && (ctx.getPlayer() == null || server.mayInteract(ctx.getPlayer(),p))
                && (role.elevator() && p.getY() > base.getY()
                    || world.isUnobstructed(defaultBlockState(),p,net.minecraft.world.phys.shapes.CollisionContext.empty())))) {
            if (ctx.getPlayer() != null) ctx.getPlayer().displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("machine.unbound_mega.space",Footprint.radius(role)*2+1,height),true);
            return null;
        }
        return super.getStateForPlacement(ctx);
    }

    public static boolean fill(ServerLevel world, BlockPos base, Machines.Role role) {
        return Footprint.visit(base,role,p -> {
            if (!world.hasChunkAt(p)) return false;
            if (world.getBlockEntity(p) instanceof MultiblockProxyEntity proxy && proxy.controllerPos().equals(base)) {
                var old = world.getBlockState(p);
                if (role.elevator() && old.getValue(MultiblockProxyBlock.OPEN))
                    world.setBlock(p,old.setValue(MultiblockProxyBlock.OPEN,false),3);
                return true;
            }
            if (!world.getBlockState(p).canBeReplaced() || world.getBlockEntity(p) != null || world.isOutsideBuildHeight(p))
                return true; // Existing station builds always take priority over retrofit cells.
            var state = Machines.PROXY.get().defaultBlockState().setValue(MultiblockProxyBlock.OPEN,false);
            if (world.setBlock(p,state,2) && world.getBlockEntity(p) instanceof MultiblockProxyEntity proxy) {
                proxy.bind(base);
                world.updateNeighborsAt(p,state.getBlock());
            }
            return true;
        });
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MachineEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel world) || type != Machines.TYPE.get()) return null;
        return (ignored, pos, current, entity) -> ((MachineEntity) entity).tick(world);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof MachineEntity machine) {
            fill(player.serverLevel(),pos,role);
            machine.placed(player);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer user && level.getBlockEntity(pos) instanceof MachineEntity machine) machine.use(user);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel world && level.getBlockEntity(pos) instanceof MachineEntity machine) {
            machine.destroy(world);
            if (!world.restoringBlockSnapshots)
                Footprint.dismantle(pos,role,p ->
                        world.getBlockState(p).is(Machines.PROXY.get()) && world.getBlockEntity(p) instanceof MultiblockProxyEntity proxy
                                ? proxy.controllerPos() : null, p -> world.removeBlock(p,false));
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
