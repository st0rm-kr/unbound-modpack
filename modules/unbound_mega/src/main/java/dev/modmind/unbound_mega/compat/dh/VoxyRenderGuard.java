package dev.modmind.unbound_mega.compat.dh;

import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.realm.RingworldZones;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.lang.reflect.Field;

/**
 * Runtime safety guard ensuring Voxy (via Roxy or native port) NEVER renders or ingests
 * distant LOD terrain inside unbound_mega:orbital_space, unbound_mega:ringworld, or Unbound
 * space/ship dimensions, preventing floating/void LOD artifacts while preserving the player's
 * configured Voxy settings in all planetary dimensions.
 */
public final class VoxyRenderGuard {
    private static boolean initialized;
    private static boolean available;
    private static Field configField;
    private static Field enableRenderingField;
    private static Field ingestEnabledField;

    private static boolean suppressed;
    private static boolean savedEnableRendering = true;
    private static boolean savedIngestEnabled = true;

    private VoxyRenderGuard() {}

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        if (!ModList.get().isLoaded("voxy") && !ModList.get().isLoaded("roxy")) {
            return;
        }
        try {
            Class<?> cfgClass = Class.forName("me.cortex.voxy.client.config.VoxyConfig");
            configField = cfgClass.getField("CONFIG");
            enableRenderingField = cfgClass.getField("enableRendering");
            ingestEnabledField = cfgClass.getField("ingestEnabled");
            available = true;
        } catch (Throwable ignored) {
            available = false;
        }
    }

    public static boolean shouldSuppress(ResourceKey<Level> dim) {
        if (dim == null) return false;
        if (dim == OrbitalZones.DIMENSION || dim == RingworldZones.DIMENSION) {
            return true;
        }
        if ("unbound".equals(dim.location().getNamespace())) {
            String path = dim.location().getPath();
            return path.contains("system")
                    || path.equals("aboard")
                    || path.equals("freighter_decks")
                    || path.equals("interrift")
                    || path.equals("interstellar");
        }
        return false;
    }

    public static void tick(Minecraft game) {
        ensureInit();
        if (!available) return;
        var level = game.level;
        if (level == null) {
            restore();
            return;
        }
        if (shouldSuppress(level.dimension())) {
            suppress();
        } else {
            restore();
        }
    }

    private static void suppress() {
        try {
            Object cfg = configField.get(null);
            if (cfg == null) return;
            if (!suppressed) {
                savedEnableRendering = enableRenderingField.getBoolean(cfg);
                savedIngestEnabled = ingestEnabledField.getBoolean(cfg);
                suppressed = true;
            }
            if (enableRenderingField.getBoolean(cfg)) {
                enableRenderingField.setBoolean(cfg, false);
            }
            if (ingestEnabledField.getBoolean(cfg)) {
                ingestEnabledField.setBoolean(cfg, false);
            }
        } catch (Throwable ignored) {}
    }

    public static void restore() {
        if (!available || !suppressed) return;
        try {
            Object cfg = configField.get(null);
            if (cfg != null) {
                enableRenderingField.setBoolean(cfg, savedEnableRendering);
                ingestEnabledField.setBoolean(cfg, savedIngestEnabled);
            }
        } catch (Throwable ignored) {
        } finally {
            suppressed = false;
        }
    }
}
