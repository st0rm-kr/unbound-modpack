package dev.modmind.unbound_mega.core.realm;

import dev.modmind.unbound_mega_api.definition.BuildableBox;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import dev.modmind.unbound_mega_api.definition.OrbitalZone;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Assign a whole cell to one definition, even when only a small deck is currently used. */
public final class OrbitalZones {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath("unbound_mega", "orbital_space"));
    public static final int STRIDE = 4096;
    private static final int LIMIT = 29_999_984;
    private static final int HALF = STRIDE / 2;
    private final Map<Integer, ResourceLocation> slots = new HashMap<>();

    public static BlockPos center(MegastructureDef def) { return origin(def.zone().slotIndex()); }

    public static boolean contains(MegastructureDef def, BlockPos pos) {
        return Math.floorDiv(pos.getX() + HALF, STRIDE) == def.zone().slotIndex()
                && pos.getZ() >= -HALF && pos.getZ() < HALF;
    }

    public static boolean buildable(MegastructureDef def, BlockPos pos) {
        BlockPos local = pos.subtract(center(def));
        for (var box : def.zone().buildableBoxes()) {
            if (local.getX() >= box.min().getX() && local.getX() <= box.max().getX()
                    && local.getY() >= box.min().getY() && local.getY() <= box.max().getY()
                    && local.getZ() >= box.min().getZ() && local.getZ() <= box.max().getZ()) return true;
        }
        return false;
    }

    public static int nextSlot(java.util.Set<Integer> used) {
        int slot = 7;
        while (used.contains(slot)) slot++;
        origin(slot);
        return slot;
    }

    public static BlockPos origin(int slot) {
        long x = (long) slot * STRIDE;
        if (slot < 0 || x + HALF > LIMIT) throw new IllegalArgumentException("slot_index out of bounds: " + slot);
        return new BlockPos((int) x, 128, 0);
    }

    public BlockPos reserve(MegastructureDef def) {
        OrbitalZone zone = def.zone();
        int slot = zone.slotIndex();
        BlockPos origin = origin(slot);
        if (zone.pressurizedRadius() >= HALF) throw new IllegalArgumentException("pressure crosses slot boundary");
        for (BuildableBox box : zone.buildableBoxes()) {
            validateCorner(box.min());
            validateCorner(box.max());
        }
        ResourceLocation previous = slots.putIfAbsent(slot, def.id());
        if (previous != null) throw new IllegalArgumentException("slot " + slot + " already belongs to " + previous);
        return origin;
    }

    private static void validateCorner(BlockPos p) {
        if (p.getX() < -HALF || p.getX() >= HALF || p.getZ() < -HALF || p.getZ() >= HALF
                || p.getY() < -192 || p.getY() >= 192) {
            throw new IllegalArgumentException("buildable box outside cell or dimension height: " + p);
        }
    }
}
