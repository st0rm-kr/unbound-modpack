package dev.modmind.unbound_mega.compat.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;
import com.simibubi.create.content.contraptions.actors.contraptionControls.ContraptionControlsBlock;
import com.simibubi.create.content.contraptions.chassis.ChassisBlockEntity;
import com.simibubi.create.content.contraptions.chassis.LinearChassisBlock;
import com.simibubi.create.content.contraptions.elevator.ElevatorColumn;
import com.simibubi.create.content.contraptions.elevator.ElevatorContactBlock;
import com.simibubi.create.content.contraptions.elevator.ElevatorContactBlockEntity;
import com.simibubi.create.content.contraptions.elevator.ElevatorPulleyBlock;
import com.simibubi.create.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.redstone.contact.RedstoneContactBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.modmind.unbound_mega.core.realm.StationLayout;
import dev.modmind.unbound_mega.core.realm.StationLayout.FloorSpec;
import dev.modmind.unbound_mega.core.realm.StationLayout.ShaftSpec;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Installs self-powered, auto-assembled Create 6.0 sci-fi elevators in all orbital megastructures,
 * replacing the legacy Quantum Elevator pads for both fresh builds and existing-save retrofits.
 *
 * Isolated inside compat.create so offline Wave5BChecks without Create on classpath stay green.
 */
public final class StationCreateElevators {
    private static final Logger LOGGER = LoggerFactory.getLogger("UnboundMega/CreateElevator");
    private static final int MOTOR_RPM = 64;

    private static final Map<BlockPos, PendingShaft> PENDING = new ConcurrentHashMap<>();

    private static final class PendingShaft {
        final BlockPos pulleyPos;
        final BlockPos firstFloorContactPos;
        final String stationName;
        int stage; // 0 = wait for kinetic propagation then assemble; 1 = wait for assembly then call to 1F
        int ticksLeft;

        PendingShaft(BlockPos pulleyPos, BlockPos firstFloorContactPos, String stationName) {
            this.pulleyPos = pulleyPos.immutable();
            this.firstFloorContactPos = firstFloorContactPos.immutable();
            this.stationName = stationName;
            this.stage = 0;
            this.ticksLeft = 6;
        }
    }

    private StationCreateElevators() {}

    public static void clearPending() {
        PENDING.clear();
    }

    /**
     * Installs Create 6.0 elevators in every shaft defined by {@code layout}.
     * Safe to run both immediately after new structure placement and as an idempotent retrofit.
     */
    public static boolean installAll(ServerLevel world, BlockPos center, StationLayout layout) {
        if (world == null || layout == null || layout.elevatorShafts() == null || layout.elevatorShafts().isEmpty()) {
            return true;
        }
        String stationName = layout.template().getPath();
        for (ShaftSpec shaft : layout.elevatorShafts()) {
            installShaft(world, center, layout, shaft, stationName);
        }
        return true;
    }

    /**
     * Advances pending auto-assembly and initial bring-to-1F tasks on the server thread.
     */
    public static void tick(ServerLevel world) {
        if (world == null || PENDING.isEmpty()) return;
        Iterator<Map.Entry<BlockPos, PendingShaft>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            PendingShaft task = it.next().getValue();
            if (!world.hasChunkAt(task.pulleyPos)) continue;
            if (--task.ticksLeft > 0) continue;

            if (!(world.getBlockEntity(task.pulleyPos) instanceof ElevatorPulleyBlockEntity pulley)) {
                it.remove();
                continue;
            }

            if (task.stage == 0) {
                if (!pulley.running) {
                    if (Math.abs(pulley.getSpeed()) < 0.01f) {
                        // Ensure motor speed is applied and wait a couple more ticks for kinetic propagation.
                        BlockPos motorPos = task.pulleyPos.east();
                        if (world.getBlockEntity(motorPos) instanceof CreativeMotorBlockEntity motor) {
                            motor.generatedSpeed.setValue(MOTOR_RPM);
                            motor.updateGeneratedRotation();
                        }
                        task.ticksLeft = 6;
                        continue;
                    }
                    pulley.clicked();
                    LOGGER.info("[MegaCreateElevator] Triggered auto-assembly for {} at {} (speed={} RPM)",
                            task.stationName, task.pulleyPos, pulley.getSpeed());
                }
                task.stage = 1;
                task.ticksLeft = 10;
            } else {
                if (!pulley.running) {
                    // Retry assembly once if the first click raced with column initialization.
                    pulley.clicked();
                    task.ticksLeft = 12;
                    continue;
                }
                callFloor(world, task.firstFloorContactPos);
                LOGGER.info("[MegaCreateElevator] Assembled & dispatched {} elevator to 1F (contact={})",
                        task.stationName, task.firstFloorContactPos);
                it.remove();
            }
        }
    }

    private static void installShaft(
            ServerLevel world,
            BlockPos center,
            StationLayout layout,
            ShaftSpec shaft,
            String stationName
    ) {
        List<FloorSpec> floors = shaft.floors();
        if (floors == null || floors.size() < 2) return;

        BlockPos base = layout.shaftWorldPos(center, shaft, 0);
        int cx = base.getX();
        int cz = base.getZ();
        int cornerY = layout.cornerPos(center).getY();

        // Force-load the shaft chunks (critical for twin-wing shafts on Wormhole Tap & Mantle Drill).
        for (int dx = -4; dx <= 4; dx += 4) {
            for (int dz = -4; dz <= 4; dz += 4) {
                world.getChunkAt(new BlockPos(cx + dx, cornerY + shaft.minLocalY(), cz + dz));
            }
        }

        int minY = cornerY + shaft.minLocalY();
        int maxY = cornerY + shaft.maxLocalY();
        int pulleyY = maxY + 5;
        BlockPos pulleyPos = new BlockPos(cx, pulleyY, cz);

        // If already running as an assembled Create elevator pulley, do not disturb it.
        if (world.getBlockEntity(pulleyPos) instanceof ElevatorPulleyBlockEntity existing && existing.running) {
            return;
        }

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState iron = AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState();
        BlockState glass = AllPaletteBlocks.FRAMED_GLASS.getDefaultState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();

        // 1. Seal shaft pit below 1F so nobody can fall into orbital space.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                setQuiet(world, cx + dx, minY - 1, cz + dz, iron);
            }
        }

        // 2. Clear the entire 3x3 vertical shaft interior (minY .. maxY + 4) — removes all old Quantum Elevators too.
        for (int y = minY; y <= maxY + 4; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    setQuiet(world, cx + dx, y, cz + dz, air);
                }
            }
        }

        // 3. Build sleek sci-fi 5x5 armored glass shaft perimeter (dx = -2..+2, dz = -2..+2).
        for (int y = minY; y <= maxY + 4; y++) {
            // Four corner steel columns
            setQuiet(world, cx - 2, y, cz - 2, iron);
            setQuiet(world, cx + 2, y, cz - 2, iron);
            setQuiet(world, cx - 2, y, cz + 2, iron);
            setQuiet(world, cx + 2, y, cz + 2, iron);

            // Side glass panes (between floors; floor doorways/contacts override specific cells below)
            for (int d = -1; d <= 1; d++) {
                setQuiet(world, cx - 2, y, cz + d, glass);
                setQuiet(world, cx + 2, y, cz + d, glass);
                setQuiet(world, cx + d, y, cz - 2, glass);
                setQuiet(world, cx + d, y, cz + 2, glass);
            }
        }

        // 4. Carve each floor landing, install Create ElevatorContact + Chinese label + concealed call button + glowing sign.
        BlockPos firstFloorContactPos = null;
        for (int idx = 0; idx < floors.size(); idx++) {
            FloorSpec floor = floors.get(idx);
            int fy = cornerY + floor.localY();

            // Solid threshold trim ring at floor level around shaft perimeter
            for (int dx = -2; dx <= 2; dx++) {
                setQuiet(world, cx + dx, fy, cz + 2, iron);
                setQuiet(world, cx + dx, fy, cz - 2, iron);
            }
            for (int dz = -1; dz <= 1; dz++) {
                setQuiet(world, cx - 2, fy, cz + dz, iron);
                setQuiet(world, cx + 2, fy, cz + dz, iron);
            }

            // South entrance doorway (dz = +2, dx = -1..+1, y = fy+1..fy+3)
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 1; dy <= 3; dy++) {
                    setQuiet(world, cx + dx, fy + dy, cz + 2, air);
                }
                setQuiet(world, cx + dx, fy + 4, cz + 2, iron);
            }
            // Clear any decorative rail/screen right in front of the South doorway if there is walkable floor underneath
            // (fixes Orbital Hub 4F dome screen at dz=+3 so players walk straight out onto the command bridge).
            for (int dx = -1; dx <= 1; dx++) {
                BlockPos stepOutFloor = new BlockPos(cx + dx, fy, cz + 3);
                if (!world.getBlockState(stepOutFloor).isAir()) {
                    for (int dy = 1; dy <= 3; dy++) {
                        BlockPos stepOutAir = new BlockPos(cx + dx, fy + dy, cz + 3);
                        if (!isCoreStationMachine(world.getBlockState(stepOutAir))) {
                            setQuiet(world, stepOutAir, air);
                        }
                    }
                }
            }

            // Optional North entrance doorway (used by Stellar Forge where 1F Forge Core & 4F Bridge open North).
            if (shaft.openNorth()) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = 1; dy <= 3; dy++) {
                        setQuiet(world, cx + dx, fy + dy, cz - 2, air);
                    }
                    setQuiet(world, cx + dx, fy + 4, cz - 2, iron);
                }
            }

            // West wall structural backing for ElevatorContact & concealed 1-block redstone call duct
            setQuiet(world, cx - 2, fy + 1, cz, iron);
            setQuiet(world, cx - 2, fy + 3, cz, iron);
            setQuiet(world, cx - 2, fy + 1, cz + 1, iron);
            setQuiet(world, cx - 2, fy + 3, cz + 1, iron);

            // Create Elevator Contact at (cx - 2, fy + 2, cz) facing EAST toward cabin's RedstoneContact
            BlockPos contactPos = new BlockPos(cx - 2, fy + 2, cz);
            if (idx == 0) firstFloorContactPos = contactPos;
            BlockState contactState = AllBlocks.ELEVATOR_CONTACT.getDefaultState()
                    .setValue(ElevatorContactBlock.FACING, Direction.EAST);
            world.setBlock(contactPos, contactState, 3);
            if (world.getBlockEntity(contactPos) instanceof ElevatorContactBlockEntity contactBe) {
                contactBe.updateName(floor.shortName(), floor.longName());
                contactBe.setChanged();
            }

            // Concealed 1-block redstone duct at (cx - 2, fy + 2, cz + 1) powered by South call button on (cx - 2, fy + 2, cz + 2)
            BlockState wireSouth = Blocks.REDSTONE_WIRE.defaultBlockState()
                    .setValue(RedStoneWireBlock.NORTH, RedstoneSide.SIDE)
                    .setValue(RedStoneWireBlock.SOUTH, RedstoneSide.SIDE);
            setQuiet(world, cx - 2, fy + 2, cz + 1, wireSouth);

            // South Call Button on front-left jamb (cx - 2, fy + 2, cz + 3) facing SOUTH
            BlockPos southBtnPos = new BlockPos(cx - 2, fy + 2, cz + 3);
            if (world.getBlockState(southBtnPos).isAir()) {
                world.setBlock(southBtnPos, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                        .setValue(ButtonBlock.FACE, AttachFace.WALL)
                        .setValue(ButtonBlock.FACING, Direction.SOUTH), 3);
            }

            // Glowing Cyan Floor Sign above South doorway (cx, fy + 4, cz + 3)
            placeGlowingFloorSign(world, new BlockPos(cx, fy + 4, cz + 3), Direction.SOUTH, floor);

            // Matching North Call Button & Glowing Sign for dual-door shafts (Stellar Forge)
            if (shaft.openNorth()) {
                setQuiet(world, cx - 2, fy + 1, cz - 1, iron);
                setQuiet(world, cx - 2, fy + 3, cz - 1, iron);
                setQuiet(world, cx - 2, fy + 2, cz - 1, wireSouth);
                BlockPos northBtnPos = new BlockPos(cx - 2, fy + 2, cz - 3);
                if (world.getBlockState(northBtnPos).isAir()) {
                    world.setBlock(northBtnPos, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                            .setValue(ButtonBlock.FACE, AttachFace.WALL)
                            .setValue(ButtonBlock.FACING, Direction.NORTH), 3);
                }
                placeGlowingFloorSign(world, new BlockPos(cx, fy + 4, cz - 3), Direction.NORTH, floor);
            }
        }

        // 5. Build the 3x3x5 Sci-Fi Create Elevator Cabin at top floor (maxY .. maxY + 4) directly below the pulley.
        // Zero Super Glue needed: axis=Y linear_chassis ONLY glues vertically, never sticking to shaft walls.
        // Only glue perimeter wall columns so zero green slime texture is visible on the open floor/door/ceiling!
        BlockState floorChassisSticky = AllBlocks.LINEAR_CHASSIS.getDefaultState()
                .setValue(LinearChassisBlock.AXIS, Direction.Axis.Y)
                .setValue(LinearChassisBlock.STICKY_TOP, true)
                .setValue(LinearChassisBlock.STICKY_BOTTOM, false);
        BlockState floorChassisClean = AllBlocks.LINEAR_CHASSIS.getDefaultState()
                .setValue(LinearChassisBlock.AXIS, Direction.Axis.Y)
                .setValue(LinearChassisBlock.STICKY_TOP, false)
                .setValue(LinearChassisBlock.STICKY_BOTTOM, false);
        BlockState roofChassisSticky = AllBlocks.LINEAR_CHASSIS.getDefaultState()
                .setValue(LinearChassisBlock.AXIS, Direction.Axis.Y)
                .setValue(LinearChassisBlock.STICKY_TOP, false)
                .setValue(LinearChassisBlock.STICKY_BOTTOM, true);
        BlockState roofChassisClean = floorChassisClean;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean isCenter = (dx == 0 && dz == 0);
                boolean isDoorThreshold = (dx == 0 && (dz == 1 || (shaft.openNorth() && dz == -1)));
                BlockPos fp = new BlockPos(cx + dx, maxY, cz + dz);
                world.setBlock(fp, (isCenter || isDoorThreshold) ? floorChassisClean : floorChassisSticky, 3);
                setChassisRange(world, fp, 3);

                BlockPos rp = new BlockPos(cx + dx, maxY + 4, cz + dz);
                world.setBlock(rp, isCenter ? roofChassisClean : roofChassisSticky, 3);
                setChassisRange(world, rp, 4);
            }
        }

        // Cabin interior walls (maxY + 1 .. maxY + 3)
        // West inner wall (dx = -1): iron backing + RedstoneContact facing WEST + sea lantern
        for (int dy = 1; dy <= 3; dy++) {
            setQuiet(world, cx - 1, maxY + dy, cz - 1, iron);
            setQuiet(world, cx - 1, maxY + dy, cz + 1, glass);
        }
        setQuiet(world, cx - 1, maxY + 1, cz, iron);
        world.setBlock(new BlockPos(cx - 1, maxY + 2, cz), AllBlocks.REDSTONE_CONTACT.getDefaultState()
                .setValue(RedstoneContactBlock.FACING, Direction.WEST), 3);
        setQuiet(world, cx - 1, maxY + 3, cz, lantern);

        // East inner wall (dx = +1): framed glass + ContraptionControls facing WEST + sea lantern
        for (int dy = 1; dy <= 3; dy++) {
            setQuiet(world, cx + 1, maxY + dy, cz - 1, glass);
            setQuiet(world, cx + 1, maxY + dy, cz + 1, glass);
        }
        setQuiet(world, cx + 1, maxY + 1, cz, iron);
        world.setBlock(new BlockPos(cx + 1, maxY + 2, cz), AllBlocks.CONTRAPTION_CONTROLS.getDefaultState()
                .setValue(ContraptionControlsBlock.FACING, Direction.WEST), 3);
        setQuiet(world, cx + 1, maxY + 3, cz, lantern);

        // South cabin entrance: automatic Create Framed Glass Sliding Door
        placeSlidingGlassDoor(world, cx, maxY + 1, cz + 1, Direction.SOUTH);
        setQuiet(world, cx, maxY + 3, cz + 1, iron);

        // North cabin wall: automatic sliding door if openNorth (Stellar Forge), else panoramic glass window
        if (shaft.openNorth()) {
            placeSlidingGlassDoor(world, cx, maxY + 1, cz - 1, Direction.NORTH);
            setQuiet(world, cx, maxY + 3, cz - 1, iron);
        } else {
            for (int dy = 1; dy <= 3; dy++) {
                setQuiet(world, cx, maxY + dy, cz - 1, glass);
            }
        }

        // 6. Install armored sci-fi hoist head at pulleyY = maxY + 5 (ElevatorPulley + 64 RPM CreativeMotor)
        for (int dx = -1; dx <= 2; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setQuiet(world, cx + dx, pulleyY, cz + dz, iron);
                setQuiet(world, cx + dx, pulleyY + 1, cz + dz, iron);
            }
        }

        world.setBlock(pulleyPos, AllBlocks.ELEVATOR_PULLEY.getDefaultState()
                .setValue(ElevatorPulleyBlock.HORIZONTAL_FACING, Direction.SOUTH), 3);

        BlockPos motorPos = pulleyPos.east();
        world.setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(CreativeMotorBlock.FACING, Direction.WEST), 3);
        if (world.getBlockEntity(motorPos) instanceof CreativeMotorBlockEntity motor) {
            motor.generatedSpeed.setValue(MOTOR_RPM);
            motor.updateGeneratedRotation();
            motor.setChanged();
        }

        // 7. Queue automatic assembly + glide down to 1F once kinetic network propagates
        if (firstFloorContactPos != null) {
            PENDING.put(pulleyPos.immutable(), new PendingShaft(pulleyPos, firstFloorContactPos, stationName));
        }
        LOGGER.info("[MegaCreateElevator] Installed Create 6.0 elevator shaft in {} at ({},{},{}), floors={} (Y={}..{})",
                stationName, cx, minY, cz, floors.size(), minY, maxY);
    }

    private static void setChassisRange(ServerLevel world, BlockPos pos, int range) {
        if (world.getBlockEntity(pos) instanceof ChassisBlockEntity chassis) {
            ScrollValueBehaviour scroll = chassis.getBehaviour(ScrollValueBehaviour.TYPE);
            if (scroll != null) {
                scroll.setValue(range);
            }
            chassis.currentlySelectedRange = range;
            chassis.setChanged();
        }
    }

    private static void placeSlidingGlassDoor(ServerLevel world, int x, int lowerY, int z, Direction facing) {
        BlockState lower = AllBlocks.FRAMED_GLASS_DOOR.getDefaultState()
                .setValue(SlidingDoorBlock.FACING, facing)
                .setValue(SlidingDoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(SlidingDoorBlock.HINGE, DoorHingeSide.LEFT)
                .setValue(SlidingDoorBlock.OPEN, false)
                .setValue(SlidingDoorBlock.VISIBLE, true);
        BlockState upper = lower.setValue(SlidingDoorBlock.HALF, DoubleBlockHalf.UPPER);
        world.setBlock(new BlockPos(x, lowerY, z), lower, 2);
        world.setBlock(new BlockPos(x, lowerY + 1, z), upper, 2);
    }

    private static void placeGlowingFloorSign(ServerLevel world, BlockPos pos, Direction facing, FloorSpec floor) {
        if (!world.getBlockState(pos).isAir()) return;
        world.setBlock(pos, Blocks.WARPED_WALL_SIGN.defaultBlockState()
                .setValue(WallSignBlock.FACING, facing), 3);
        if (world.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            SignText text = sign.getFrontText()
                    .setColor(DyeColor.CYAN)
                    .setHasGlowingText(true)
                    .setMessage(0, Component.empty())
                    .setMessage(1, Component.literal("[ " + floor.shortName() + " ]"))
                    .setMessage(2, Component.literal(floor.longName()))
                    .setMessage(3, Component.empty());
            sign.setText(text, true);
            sign.setChanged();
        }
    }

    private static void callFloor(ServerLevel world, BlockPos contactPos) {
        BlockState state = world.getBlockState(contactPos);
        if (!(state.getBlock() instanceof ElevatorContactBlock contactBlock)) return;
        ElevatorColumn.ColumnCoords coords = ElevatorContactBlock.getColumnCoords(world, contactPos);
        if (coords == null) return;
        ElevatorColumn column = ElevatorColumn.get(world, coords);
        if (column == null) return;
        contactBlock.callToContactAndUpdate(column, state, world, contactPos, false);
    }

    private static boolean isCoreStationMachine(BlockState state) {
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("unbound_mega") && !id.getPath().equals("quantum_elevator");
    }

    private static void setQuiet(ServerLevel world, int x, int y, int z, BlockState state) {
        setQuiet(world, new BlockPos(x, y, z), state);
    }

    private static void setQuiet(ServerLevel world, BlockPos pos, BlockState state) {
        if (world.getBlockState(pos).hasBlockEntity()) {
            world.removeBlockEntity(pos);
        }
        world.setBlock(pos, state, 18);
    }
}
