package dev.modmind.unbound_integration.compat;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;

/**
 * Reflection helper for syncing Dyson Cube Project's EMRailEjectorBlockEntity state
 * to nearby clients. Upstream 1.0.5 accidentally overwrites its first setOnTickWork
 * progress sync callback with its power-drain callback, leaving client progress at 0
 * (suppressing both charging arcs and the railgun sound) and never syncing yaw/pitch.
 */
public final class DysonRailEjectorCompatHelper {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static volatile boolean initialized;
    private static volatile boolean available;

    private static Method syncObjectMethod;
    private static Method getProgressBarMethod;
    private static Method getProgressMethod;
    private static Method getMaxProgressMethod;
    private static Method getCurrentYawMethod;
    private static Method getCurrentPitchMethod;
    private static Method getLastExecutionMethod;
    private static Field currentYawField;
    private static Field currentPitchField;

    private DysonRailEjectorCompatHelper() {}

    private static void ensureInit(Object tile) {
        if (initialized) {
            return;
        }
        synchronized (DysonRailEjectorCompatHelper.class) {
            if (initialized) {
                return;
            }
            try {
                Class<?> tileClass = tile.getClass();
                syncObjectMethod = tileClass.getMethod("syncObject", Object.class);
                getProgressBarMethod = tileClass.getMethod("getProgressBarComponent");
                getCurrentYawMethod = tileClass.getMethod("getCurrentYaw");
                getCurrentPitchMethod = tileClass.getMethod("getCurrentPitch");
                getLastExecutionMethod = tileClass.getMethod("getLastExecution");

                Class<?> progressBarClass = getProgressBarMethod.getReturnType();
                getProgressMethod = progressBarClass.getMethod("getProgress");
                getMaxProgressMethod = progressBarClass.getMethod("getMaxProgress");

                currentYawField = tileClass.getDeclaredField("currentYaw");
                currentYawField.setAccessible(true);
                currentPitchField = tileClass.getDeclaredField("currentPitch");
                currentPitchField.setAccessible(true);
                available = true;
            } catch (Throwable t) {
                LOGGER.warn("[UnboundDysonFix] Failed to initialize EMRailEjector reflection bridge", t);
                available = false;
            } finally {
                initialized = true;
            }
        }
    }

    public static void syncProgress(BlockEntity tile) {
        if (tile == null) {
            return;
        }
        ensureInit(tile);
        if (!available) {
            return;
        }
        try {
            Object bar = getProgressBarMethod.invoke(tile);
            if (bar != null) {
                syncObjectMethod.invoke(tile, bar);
            }
        } catch (Throwable ignored) {
        }
    }

    public static int getProgress(BlockEntity tile) {
        if (tile == null) {
            return 0;
        }
        ensureInit(tile);
        if (!available) {
            return 0;
        }
        try {
            Object bar = getProgressBarMethod.invoke(tile);
            if (bar != null) {
                return ((Number) getProgressMethod.invoke(bar)).intValue();
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    public static int getMaxProgress(BlockEntity tile) {
        if (tile == null) {
            return 100;
        }
        ensureInit(tile);
        if (!available) {
            return 100;
        }
        try {
            Object bar = getProgressBarMethod.invoke(tile);
            if (bar != null) {
                int max = ((Number) getMaxProgressMethod.invoke(bar)).intValue();
                return max > 0 ? max : 100;
            }
        } catch (Throwable ignored) {
        }
        return 100;
    }

    public static float getCurrentYaw(BlockEntity tile) {
        if (tile == null) {
            return 180.0f;
        }
        ensureInit(tile);
        if (!available) {
            return 180.0f;
        }
        try {
            return ((Number) getCurrentYawMethod.invoke(tile)).floatValue();
        } catch (Throwable ignored) {
            return 180.0f;
        }
    }

    public static float getCurrentPitch(BlockEntity tile) {
        if (tile == null) {
            return 90.0f;
        }
        ensureInit(tile);
        if (!available) {
            return 90.0f;
        }
        try {
            return ((Number) getCurrentPitchMethod.invoke(tile)).floatValue();
        } catch (Throwable ignored) {
            return 90.0f;
        }
    }

    public static long getLastExecution(BlockEntity tile) {
        if (tile == null) {
            return 0L;
        }
        ensureInit(tile);
        if (!available) {
            return 0L;
        }
        try {
            return ((Number) getLastExecutionMethod.invoke(tile)).longValue();
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    public static void syncAngle(BlockEntity tile, float yaw, float pitch, boolean syncYaw, boolean syncPitch) {
        if (tile == null) {
            return;
        }
        ensureInit(tile);
        if (!available) {
            return;
        }
        try {
            if (syncYaw) {
                syncObjectMethod.invoke(tile, Float.valueOf(yaw));
            }
            if (syncPitch && (!syncYaw || Float.compare(yaw, pitch) != 0)) {
                syncObjectMethod.invoke(tile, Float.valueOf(pitch));
            }
        } catch (Throwable ignored) {
        }
    }
}
