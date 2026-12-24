package dev.modmind.unbound_integration.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches and stabilizes Carry On's carried render Entity per player so EMF + Fresh Animations
 * never sees an incrementing entity ID every frame or un-zeroed head/body rotation deltas.
 */
public final class CarryOnRenderCache {
    private record CachedCarry(Level level, CompoundTag nbt, Entity entity) {}

    private static final Map<UUID, CachedCarry> CACHE = new ConcurrentHashMap<>();
    private static volatile boolean reflectInit;
    private static Method getCarryDataMethod;
    private static Method getContentNbtMethod;

    private CarryOnRenderCache() {}

    private static CompoundTag readCarryNbt(Player player) {
        if (!reflectInit) {
            synchronized (CarryOnRenderCache.class) {
                if (!reflectInit) {
                    try {
                        Class<?> mgr = Class.forName("tschipp.carryon.common.carry.CarryOnDataManager");
                        Class<?> data = Class.forName("tschipp.carryon.common.carry.CarryOnData");
                        getCarryDataMethod = mgr.getMethod("getCarryData", Player.class);
                        getContentNbtMethod = data.getMethod("getContentNbt");
                    } catch (Throwable ignored) {
                        getCarryDataMethod = null;
                        getContentNbtMethod = null;
                    }
                    reflectInit = true;
                }
            }
        }
        if (getCarryDataMethod == null || getContentNbtMethod == null) return null;
        try {
            Object data = getCarryDataMethod.invoke(null, player);
            if (data == null) return null;
            Object tag = getContentNbtMethod.invoke(data);
            return tag instanceof CompoundTag ct ? ct : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void stabilize(Entity entity, Player player) {
        if (entity == null || player == null) return;
        int stableId = 0x40000000 | (entity.getUUID().hashCode() & 0x3FFFFFFF);
        if (entity.getId() != stableId) {
            entity.setId(stableId);
        }
        entity.setXRot(0.0F);
        entity.xRotO = 0.0F;
        entity.setYRot(0.0F);
        entity.yRotO = 0.0F;
        entity.setYHeadRot(0.0F);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.setOnGround(true);
        entity.tickCount = player.tickCount;
        entity.xo = player.getX();
        entity.yo = player.getY();
        entity.zo = player.getZ();
        entity.xOld = player.getX();
        entity.yOld = player.getY();
        entity.zOld = player.getZ();
        if (entity instanceof LivingEntity living) {
            living.yHeadRot = 0.0F;
            living.yHeadRotO = 0.0F;
            living.yBodyRot = 0.0F;
            living.yBodyRotO = 0.0F;
            living.hurtTime = 0;
            living.hurtDuration = 0;
            living.walkAnimation.setSpeed(0.0F);
        }
    }

    public static Entity getCached(Player player) {
        if (player == null) return null;
        CompoundTag nbt = readCarryNbt(player);
        if (nbt == null) return null;
        CachedCarry entry = CACHE.get(player.getUUID());
        if (entry != null && entry.level() == player.level() && nbt.equals(entry.nbt())) {
            stabilize(entry.entity(), player);
            return entry.entity();
        }
        return null;
    }

    public static void storeAndStabilize(Player player, Entity entity) {
        if (player == null || entity == null) return;
        stabilize(entity, player);
        CompoundTag nbt = readCarryNbt(player);
        if (nbt != null) {
            if (CACHE.size() > 64) {
                CACHE.clear();
            }
            CACHE.put(player.getUUID(), new CachedCarry(player.level(), nbt.copy(), entity));
        }
    }
}
