package dev.modmind.unbound_integration.motor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.KineticScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for the Singularity Electric Motor.
 * <ul>
 *   <li>Unlimited stress capacity: starts at 100,000,000 SU and automatically scales upward if a
 *       network ever approaches half capacity, guaranteeing zero overstress without float overflow.</li>
 *   <li>Dynamic FE consumption: 16 FE/t idle; 1 FE/t per 16 SU of actual live network stress load.</li>
 *   <li>Internal 10,000,000 FE buffer accepting up to 1,000,000 FE/t from any non-shaft face.</li>
 * </ul>
 */
public class SingularityElectricMotorBlockEntity extends GeneratingKineticBlockEntity {

    public static final int DEFAULT_SPEED = 64;
    public static final int MAX_SPEED = 256;
    public static final int ENERGY_CAPACITY = 10_000_000;
    public static final int MAX_ENERGY_INPUT = 1_000_000;
    public static final int IDLE_FE_PER_TICK = 16;
    public static final float SU_PER_FE = 16.0f;
    public static final float BASE_STRESS_CAPACITY = 100_000_000.0f;

    private static final String TAG_ENERGY = "Energy";
    private static final String TAG_ACTIVE = "Active";
    private static final String TAG_FE_DRAW = "CurrentFeDraw";
    private static final String TAG_STRESS_FLOOR = "DynamicStressFloor";

    protected ScrollValueBehaviour generatedSpeed;
    private final MotorEnergyStorage energy = new MotorEnergyStorage(ENERGY_CAPACITY, MAX_ENERGY_INPUT);

    private boolean active = false;
    private boolean initializedOnce = false;
    private int currentFePerTick = 0;
    private float dynamicStressCapacity = BASE_STRESS_CAPACITY;
    private int syncTicker = 0;
    private int resyncCooldown = 0;

    public SingularityElectricMotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        generatedSpeed = new KineticScrollValueBehaviour(
                Component.translatable("unbound_integration.gui.singularity_motor.speed"),
                this,
                new SingularityMotorValueBox());
        generatedSpeed.between(-MAX_SPEED, MAX_SPEED);
        generatedSpeed.value = DEFAULT_SPEED;
        generatedSpeed.withCallback(i -> updateGeneratedRotation());
        behaviours.add(generatedSpeed);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || Math.abs(getGeneratedSpeed() - getTheoreticalSpeed()) > 0.01f) {
            updateGeneratedRotation();
        }
    }

    public @Nullable IEnergyStorage getEnergyStorage(@Nullable Direction side) {
        if (side != null && side == getBlockState().getValue(SingularityElectricMotorBlock.FACING)) {
            return null;
        }
        return energy;
    }

    public void onRedstoneChanged() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (isRedstonePaused() && active) {
            active = false;
            currentFePerTick = 0;
            syncActiveBlockState(false);
            updateGeneratedRotation();
            sendData();
        } else if (!isRedstonePaused()) {
            updateGeneratedRotation();
        }
    }

    private boolean isRedstonePaused() {
        BlockState state = getBlockState();
        return state.hasProperty(SingularityElectricMotorBlock.POWERED)
                && state.getValue(SingularityElectricMotorBlock.POWERED);
    }

    private float getLiveNetworkStress() {
        if (hasNetwork()) {
            KineticNetwork net = getOrCreateNetwork();
            if (net != null) {
                return Math.max(0.0f, net.calculateStress());
            }
        }
        return Math.max(0.0f, this.stress);
    }

    public int computeRequiredFePerTick() {
        if (isRedstonePaused() || generatedSpeed == null || generatedSpeed.getValue() == 0) {
            return 0;
        }
        float loadStress = getLiveNetworkStress();
        int dynamicFe = (int) Math.ceil(loadStress / SU_PER_FE);
        int clamped = Math.max(IDLE_FE_PER_TICK, dynamicFe);
        return Math.min(clamped, MAX_ENERGY_INPUT);
    }

    @Override
    public float getGeneratedSpeed() {
        if (!SingularityMotorRegistry.SINGULARITY_ELECTRIC_MOTOR_BLOCK.get().equals(getBlockState().getBlock())) {
            return 0;
        }
        if (!active || isRedstonePaused() || generatedSpeed == null) {
            return 0;
        }
        return convertToDirection(generatedSpeed.getValue(), getBlockState().getValue(SingularityElectricMotorBlock.FACING));
    }

    @Override
    public float calculateAddedStressCapacity() {
        if (!active || isRedstonePaused()) {
            this.lastCapacityProvided = 0;
            return 0;
        }
        float speedAbs = Math.abs(getGeneratedSpeed());
        if (speedAbs < 0.001f) {
            this.lastCapacityProvided = 0;
            return 0;
        }
        float capacityPerRpm = dynamicStressCapacity / speedAbs;
        this.lastCapacityProvided = capacityPerRpm;
        return capacityPerRpm;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }

        if (!initializedOnce) {
            initializedOnce = true;
            updateGeneratedRotation();
        }

        boolean paused = isRedstonePaused();
        int targetRpm = generatedSpeed != null ? generatedSpeed.getValue() : 0;
        boolean stateChanged = false;

        if (paused || targetRpm == 0) {
            if (active || currentFePerTick != 0) {
                active = false;
                currentFePerTick = 0;
                stateChanged = true;
            }
        } else {
            // Auto-scale dynamic capacity floor if network load ever approaches half capacity
            float liveStress = getLiveNetworkStress();
            if (active && liveStress >= dynamicStressCapacity * 0.5f) {
                dynamicStressCapacity = Math.max(BASE_STRESS_CAPACITY, liveStress * 2.0f);
                updateGeneratedRotation();
                stateChanged = true;
            }

            int requiredFe = computeRequiredFePerTick();
            if (!active) {
                // Hysteresis: require at least 2 ticks of energy before spinning up to avoid flicker
                int startThreshold = Math.max(requiredFe * 2, IDLE_FE_PER_TICK * 2);
                if (energy.getEnergyStored() >= startThreshold) {
                    active = true;
                    energy.consumeInternal(requiredFe);
                    currentFePerTick = requiredFe;
                    stateChanged = true;
                } else if (currentFePerTick != 0) {
                    currentFePerTick = 0;
                    stateChanged = true;
                }
            } else {
                if (energy.getEnergyStored() >= requiredFe) {
                    energy.consumeInternal(requiredFe);
                    if (currentFePerTick != requiredFe) {
                        currentFePerTick = requiredFe;
                    }
                    // Gentle cooldown-guarded resync after chunk/NBT reload so we never trigger Create's flicker breaker
                    if (resyncCooldown > 0) {
                        resyncCooldown--;
                    } else if (preventSpeedUpdate <= 0 && !reActivateSource
                            && Math.abs(getSpeed() - getGeneratedSpeed()) > 0.01f) {
                        resyncCooldown = 20;
                        stateChanged = true;
                    }
                } else {
                    active = false;
                    currentFePerTick = 0;
                    stateChanged = true;
                }
            }
        }

        if (stateChanged) {
            syncActiveBlockState(active);
            updateGeneratedRotation();
            setChanged();
            sendData();
            syncTicker = 0;
        } else {
            syncTicker++;
            if (syncTicker >= 10) {
                syncTicker = 0;
                sendData();
            }
        }
    }

    private void syncActiveBlockState(boolean isActive) {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(SingularityElectricMotorBlock.ACTIVE)
                && state.getValue(SingularityElectricMotorBlock.ACTIVE) != isActive) {
            level.setBlock(worldPosition, state.setValue(SingularityElectricMotorBlock.ACTIVE, isActive), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.putInt(TAG_ENERGY, energy.getEnergyStored());
        compound.putBoolean(TAG_ACTIVE, active);
        compound.putInt(TAG_FE_DRAW, currentFePerTick);
        compound.putFloat(TAG_STRESS_FLOOR, dynamicStressCapacity);
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        energy.setStoredInternal(compound.getInt(TAG_ENERGY));
        active = compound.getBoolean(TAG_ACTIVE);
        currentFePerTick = compound.getInt(TAG_FE_DRAW);
        float loadedFloor = compound.getFloat(TAG_STRESS_FLOOR);
        dynamicStressCapacity = Math.max(BASE_STRESS_CAPACITY, loadedFloor);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CreateLang.translate("gui.goggles.kinetic_stats")
                .forGoggles(tooltip);

        NumberFormat fmt = NumberFormat.getIntegerInstance(Locale.US);
        int targetRpm = generatedSpeed != null ? generatedSpeed.getValue() : 0;

        // Status line
        Component statusText;
        if (isRedstonePaused()) {
            statusText = Component.translatable("unbound_integration.gui.singularity_motor.status_redstone")
                    .withStyle(ChatFormatting.RED);
        } else if (targetRpm == 0) {
            statusText = Component.translatable("unbound_integration.gui.singularity_motor.status_stopped")
                    .withStyle(ChatFormatting.GRAY);
        } else if (!active) {
            statusText = Component.translatable("unbound_integration.gui.singularity_motor.status_no_power")
                    .withStyle(ChatFormatting.GOLD);
        } else {
            statusText = Component.translatable("unbound_integration.gui.singularity_motor.status_running")
                    .withStyle(ChatFormatting.GREEN);
        }

        CreateLang.text("")
                .add(Component.translatable("unbound_integration.gui.singularity_motor.status_label")
                        .withStyle(ChatFormatting.GRAY))
                .space()
                .add(statusText)
                .forGoggles(tooltip, 1);

        // Unlimited stress capacity
        CreateLang.text("")
                .add(Component.translatable("unbound_integration.gui.singularity_motor.capacity_label")
                        .withStyle(ChatFormatting.GRAY))
                .space()
                .add(Component.translatable(active
                                ? "unbound_integration.gui.singularity_motor.capacity_unlimited"
                                : "unbound_integration.gui.singularity_motor.capacity_offline")
                        .withStyle(active ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY))
                .forGoggles(tooltip, 1);

        // Speed
        CreateLang.text("")
                .add(Component.translatable("unbound_integration.gui.singularity_motor.speed_label")
                        .withStyle(ChatFormatting.GRAY))
                .space()
                .add(Component.literal(Math.abs(targetRpm) + " RPM")
                        .withStyle(active ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY))
                .forGoggles(tooltip, 1);

        // Live connected network stress load
        long displayStress = Math.round(Math.max(0.0f, this.stress));
        CreateLang.text("")
                .add(Component.translatable("unbound_integration.gui.singularity_motor.load_label")
                        .withStyle(ChatFormatting.GRAY))
                .space()
                .add(Component.literal(fmt.format(displayStress) + " SU")
                        .withStyle(ChatFormatting.YELLOW))
                .forGoggles(tooltip, 1);

        // Dynamic FE draw
        CreateLang.text("")
                .add(Component.translatable("unbound_integration.gui.singularity_motor.fe_draw_label")
                        .withStyle(ChatFormatting.GRAY))
                .space()
                .add(Component.literal(fmt.format(currentFePerTick) + " FE/t")
                        .withStyle(ChatFormatting.AQUA))
                .forGoggles(tooltip, 1);

        // Energy buffer
        CreateLang.text("")
                .add(Component.translatable("unbound_integration.gui.singularity_motor.energy_label")
                        .withStyle(ChatFormatting.GRAY))
                .space()
                .add(Component.literal(fmt.format(energy.getEnergyStored()) + " / " + fmt.format(ENERGY_CAPACITY) + " FE")
                        .withStyle(ChatFormatting.GOLD))
                .forGoggles(tooltip, 1);

        return true;
    }

    public int getEnergyStored() {
        return energy.getEnergyStored();
    }

    public int getCurrentFePerTick() {
        return currentFePerTick;
    }

    public boolean isMotorActive() {
        return active;
    }

    private final class MotorEnergyStorage extends EnergyStorage {
        MotorEnergyStorage(int capacity, int maxReceive) {
            super(capacity, maxReceive, 0, 0);
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            int accepted = super.receiveEnergy(toReceive, simulate);
            if (!simulate && accepted > 0) {
                setChanged();
            }
            return accepted;
        }

        void consumeInternal(int amount) {
            if (amount <= 0) {
                return;
            }
            int next = Math.max(0, this.energy - amount);
            if (next != this.energy) {
                this.energy = next;
                setChanged();
            }
        }

        void setStoredInternal(int amount) {
            this.energy = Math.max(0, Math.min(this.capacity, amount));
        }
    }

    private static final class SingularityMotorValueBox extends ValueBoxTransform.Sided {
        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 8, 15.1);
        }

        @Override
        public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
            Direction facing = state.getValue(SingularityElectricMotorBlock.FACING);
            return super.getLocalOffset(level, pos, state)
                    .add(Vec3.atLowerCornerOf(facing.getNormal()).scale(-1.0 / 16.0));
        }

        @Override
        public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
            super.rotate(level, pos, state, ms);
            Direction facing = state.getValue(SingularityElectricMotorBlock.FACING);
            if (facing.getAxis() == Direction.Axis.Y) {
                return;
            }
            if (getSide() != Direction.UP) {
                return;
            }
            TransformStack.of(ms).rotateZDegrees(-AngleHelper.horizontalAngle(facing) + 180);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction direction) {
            Direction facing = state.getValue(SingularityElectricMotorBlock.FACING);
            if (facing.getAxis() != Direction.Axis.Y && direction == Direction.DOWN) {
                return false;
            }
            return direction.getAxis() != facing.getAxis();
        }
    }
}
