package dev.modmind.unbound_mega.compat.create;

import com.simibubi.create.content.kinetics.base.*;
import dev.modmind.unbound_mega.orbit.Cell;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Turbine extends KineticBlock implements EntityBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static Supplier<BlockEntityType<Rotor>> type;

    private Turbine() {
        super(Properties.of().strength(5, 12).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
    }

    public static void register(String name, DeferredRegister.Blocks blocks, DeferredRegister.Items items,
            DeferredRegister<BlockEntityType<?>> entities, IEventBus bus) {
        var block = blocks.register(name, Turbine::new);
        items.registerSimpleBlockItem(block);
        type = entities.register(name, () -> BlockEntityType.Builder.of(Rotor::new, block.get()).build(null));
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type.get(), (rotor, side) -> rotor.cell));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction.Axis axis = ctx.getHorizontalDirection().getClockWise().getAxis();
        return defaultBlockState().setValue(AXIS, axis);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction side) {
        return side.getAxis() == state.getValue(AXIS);
    }

    @Override
    protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        return net.minecraft.world.level.block.RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Rotor(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> actual) {
        return actual == type.get() ? (world, pos, block, be) -> ((Rotor) be).tick() : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Rotor rotor) {
            rotor.rpm = rotor.rpm == 256 ? 64 : rotor.rpm * 2;
            rotor.updateGeneratedRotation();
            rotor.notifyUpdate();
            String sides = state.getValue(AXIS) == Direction.Axis.X ? "东西" : "南北";
            player.displayClientMessage(Component.literal(rotor.rpm + " RPM · 262,144 SU（从" + sides + "两侧接入传动杆）"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static final class Rotor extends GeneratingKineticBlockEntity {
        final Cell cell = new Cell(this::setChanged);
        int rpm = 64;
        boolean running;

        Rotor(BlockPos pos, BlockState state) {
            super(type.get(), pos, state);
        }

        @Override
        public float getGeneratedSpeed() {
            return running ? rpm : 0;
        }

        public boolean isRunning() {
            return running;
        }

        @Override
        public float calculateAddedStressCapacity() {
            return lastCapacityProvided = 262144f / rpm;
        }

        @Override
        public void tick() {
            super.tick();
            if (level.isClientSide) return;
            boolean powered = cell.pay(4000, false);
            if (running != powered) {
                running = powered;
                updateGeneratedRotation();
                notifyUpdate();
            }
        }

        @Override
        protected void write(CompoundTag tag, HolderLookup.Provider lookup, boolean packet) {
            super.write(tag, lookup, packet);
            tag.putInt("rpm", rpm);
            tag.putInt("charge", cell.getEnergyStored());
            tag.putBoolean("running", running);
        }

        @Override
        protected void read(CompoundTag tag, HolderLookup.Provider lookup, boolean packet) {
            super.read(tag, lookup, packet);
            rpm = switch (tag.getInt("rpm")) { case 128 -> 128; case 256 -> 256; default -> 64; };
            running = tag.getBoolean("running");
            cell.restore(tag.getInt("charge"));
        }
    }
}
