package dev.modmind.unbound_mega.machine;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class MultiblockProxyEntity extends BlockEntity {
    private BlockPos offset = BlockPos.ZERO;

    public MultiblockProxyEntity(BlockPos pos, BlockState state) {
        super(Machines.PROXY_TYPE.get(), pos, state);
    }

    public BlockPos controllerPos() { return worldPosition.offset(offset); }

    void bind(BlockPos base) {
        offset = base.subtract(worldPosition);
        setChanged();
        level.invalidateCapabilities(worldPosition);
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }

    public MachineEntity controller() {
        var base = controllerPos();
        if (level == null || offset.equals(BlockPos.ZERO) || !level.hasChunkAt(base)
                || !(level.getBlockState(base).getBlock() instanceof MachineBlock block)
                || !Footprint.owns(base, worldPosition, block.role)) return null;
        return level.getBlockEntity(base) instanceof MachineEntity machine && !machine.isRemoved() ? machine : null;
    }

    @Override public void onLoad() {
        super.onLoad();
        if (!level.isClientSide) level.scheduleTick(worldPosition, getBlockState().getBlock(), 5);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putLong("controllerPos", offset.asLong());
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        offset = BlockPos.of(tag.getLong("controllerPos"));
        if (Math.abs(offset.getX()) > 2 || Math.abs(offset.getZ()) > 2 || offset.getY() > 0 || offset.getY() < -4)
            offset = BlockPos.ZERO;
    }

    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) {
        return saveWithoutMetadata(lookup);
    }
}
