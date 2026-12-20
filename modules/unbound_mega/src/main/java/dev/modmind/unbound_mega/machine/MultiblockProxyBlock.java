package dev.modmind.unbound_mega.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class MultiblockProxyBlock extends Block implements EntityBlock {
    static final BooleanProperty OPEN = BooleanProperty.create("open");

    MultiblockProxyBlock() {
        super(Properties.of().strength(4,12).sound(SoundType.METAL).noOcclusion().noLootTable()
                .isSuffocating((s,l,p) -> false).isViewBlocking((s,l,p) -> false).pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(OPEN,false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(OPEN); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MultiblockProxyEntity(pos,state); }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    public static net.minecraft.network.chat.Component displayName(BlockGetter world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof MultiblockProxyEntity proxy && proxy.controller() != null
                ? proxy.controller().getBlockState().getBlock().getName() : net.minecraft.network.chat.Component.translatable("block.unbound_mega.multiblock_proxy");
    }

    @Override public net.minecraft.world.item.ItemStack getCloneItemStack(BlockState state, net.minecraft.world.phys.HitResult hit,
            LevelReader level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof MultiblockProxyEntity proxy && proxy.controller() != null)
            return new net.minecraft.world.item.ItemStack(proxy.controller().getBlockState().getBlock());
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer user && level.getBlockEntity(pos) instanceof MultiblockProxyEntity proxy) {
            var machine = proxy.controller();
            if (machine != null) machine.use(user);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (world.getBlockEntity(pos) instanceof MultiblockProxyEntity proxy) {
            if (!world.hasChunkAt(proxy.controllerPos())) world.scheduleTick(pos,this,40);
            else if (proxy.controller() == null) world.removeBlock(pos,false);
            else world.invalidateCapabilities(pos);
        } else world.removeBlock(pos,false);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && level instanceof ServerLevel world
                && !world.restoringBlockSnapshots && world.getBlockEntity(pos) instanceof MultiblockProxyEntity proxy) {
            // The old controller state is already gone during controller-driven teardown.
            var base = proxy.controllerPos();
            if (!base.equals(pos) && world.getBlockState(base).getBlock() instanceof MachineBlock && proxy.controller() != null)
                world.destroyBlock(base,true);
        }
        super.onRemove(state,level,pos,next,moved);
    }
}
