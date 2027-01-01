package dev.modmind.unbound_integration.motor;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Singularity Electric Motor: an endgame Create kinetic generator with unlimited stress capacity
 * (auto-scaling dynamic floor, never overstresses while powered) and dynamic FE draw proportional
 * to actual connected network stress (idle 16 FE/t, active 1 FE/t per 16 SU).
 */
public class SingularityElectricMotorBlock extends DirectionalKineticBlock
        implements IBE<SingularityElectricMotorBlockEntity> {

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public SingularityElectricMotorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(POWERED, false)
                .setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED, ACTIVE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        return AllShapes.MOTOR_BLOCK.get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction preferred = getPreferredFacing(context);
        BlockState base;
        if ((context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) || preferred == null) {
            base = super.getStateForPlacement(context);
        } else {
            base = defaultBlockState().setValue(FACING, preferred);
        }
        if (base == null) {
            base = defaultBlockState();
        }
        boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
        return base.setValue(POWERED, powered).setValue(ACTIVE, false);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hideStressImpact() {
        return true;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction == null || direction.getOpposite() != state.getValue(FACING);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (level.isClientSide) {
            return;
        }
        boolean currentlyPowered = state.getValue(POWERED);
        boolean hasSignal = level.hasNeighborSignal(pos);
        if (currentlyPowered != hasSignal) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean hasSignal = level.hasNeighborSignal(pos);
        if (state.getValue(POWERED) != hasSignal) {
            BlockState updated = state.setValue(POWERED, hasSignal);
            if (hasSignal) {
                updated = updated.setValue(ACTIVE, false);
            }
            level.setBlock(pos, updated, Block.UPDATE_ALL);
            withBlockEntityDo(level, pos, SingularityElectricMotorBlockEntity::onRedstoneChanged);
        }
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }

    @Override
    public Class<SingularityElectricMotorBlockEntity> getBlockEntityClass() {
        return SingularityElectricMotorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SingularityElectricMotorBlockEntity> getBlockEntityType() {
        return SingularityMotorRegistry.SINGULARITY_ELECTRIC_MOTOR_BE.get();
    }
}
