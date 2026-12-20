package dev.modmind.unbound_mega.machine;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import static dev.modmind.unbound_mega.machine.Machines.Role.*;

public final class Footprint {
    public static void preview(BlockPos base,Machines.Role role,java.util.function.Consumer<BlockPos> draw) {
        draw.accept(base);
        visit(base,role,cell -> { draw.accept(cell); return true; });
    }

    public static int height(Machines.Role role) {
        return switch (role) {
            case SPACE_ELEVATOR_BASE -> 14;
            case MANTLE_DRILL_ANCHOR, RIFT_TAP_ANCHOR -> 10;
            case COMMAND_HOLOTABLE, PLANETARY_LOGISTICS_PAD, ORBITAL_DROP_RECEIVER -> 2;
            case SPACE_ELEVATOR_TERMINAL, STELLAR_RAY_RECEIVER -> 4;
            case ORBITAL_DROP_SENDER, MASS_LAUNCHER, ORBITAL_HARVESTER_CORE, STELLAR_FORGE_CORE -> 3;
            default -> 1;
        };
    }

    public static boolean ports(Machines.Role role, int layer, Direction face) {
        if (role == Machines.Role.SPACE_ELEVATOR_TERMINAL) return false;
        return (role != MASS_LAUNCHER && role != Machines.Role.SPACE_ELEVATOR_BASE)
                || layer == 0 && face != null && face != Direction.UP;
    }

    public static int radius(Machines.Role role) {
        return switch (role) {
            case SPACE_ELEVATOR_BASE, MANTLE_DRILL_ANCHOR, RIFT_TAP_ANCHOR -> 3;
            default -> 1;
        };
    }
    public static boolean visit(BlockPos base, int height, Predicate<BlockPos> check) { return visit(base,height,1,check); }
    public static boolean visit(BlockPos base, Machines.Role role, Predicate<BlockPos> check) { return visit(base,height(role),radius(role),check); }
    private static boolean visit(BlockPos base, int height, int radius, Predicate<BlockPos> check) {
        if (height == 1) return true;
        for (var cursor : BlockPos.betweenClosed(base.offset(-radius,0,-radius), base.offset(radius,height-1,radius)))
            if (!cursor.equals(base) && !check.test(cursor.immutable())) return false;
        return true;
    }

    public static void dismantle(BlockPos base, Machines.Role role, java.util.function.Function<BlockPos,BlockPos> owner,
            java.util.function.Consumer<BlockPos> remove) {
        visit(base,role,cell -> {
            if (base.equals(owner.apply(cell))) remove.accept(cell);
            return true;
        });
    }
    public static void dismantle(BlockPos base, int height, java.util.function.Function<BlockPos,BlockPos> owner,
                                  java.util.function.Consumer<BlockPos> remove) {
        visit(base,height,p -> {
            if (base.equals(owner.apply(p))) remove.accept(p);
            return true;
        });
    }

    public static boolean owns(BlockPos base, BlockPos cell, Machines.Role role) { return owns(base,cell,height(role),radius(role)); }
    public static boolean owns(BlockPos base, BlockPos cell, int height) { return owns(base,cell,height,1); }
    private static boolean owns(BlockPos base, BlockPos cell, int height, int radius) {
        return height > 1 && !cell.equals(base) && Math.abs(cell.getX()-base.getX()) <= radius
                && Math.abs(cell.getZ()-base.getZ()) <= radius && cell.getY() >= base.getY()
                && cell.getY() < base.getY()+height;
    }
}
