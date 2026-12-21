package dev.modmind.pocketbosses;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class RevivalAltarBlock extends BaseEntityBlock {
    public static final MapCodec<RevivalAltarBlock> CODEC=simpleCodec(RevivalAltarBlock::new);
    private static final VoxelShape SHAPE=Shapes.or(box(0,0,0,16,4,16),box(3,4,3,13,10,13),box(0,10,0,16,14,16));
    public RevivalAltarBlock(Properties p) { super(p); }
    @Override public MapCodec<RevivalAltarBlock> codec() { return CODEC; }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new RevivalAltarBlockEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type) {
        return createTickerHelper(type,ModMindEntry.ALTAR_ENTITY.get(),RevivalAltarBlockEntity::tick);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit) {
        if (l.getBlockEntity(pos) instanceof RevivalAltarBlockEntity altar && altar.use(p,stack))
            return ItemInteractionResult.sidedSuccess(l.isClientSide);
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected void onRemove(BlockState state,Level l,BlockPos pos,BlockState next,boolean moving) {
        if (!state.is(next.getBlock()) && !l.isClientSide && l.getBlockEntity(pos) instanceof RevivalAltarBlockEntity altar)
            altar.eject();
        super.onRemove(state,l,pos,next,moving);
    }
}
