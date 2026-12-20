package dev.modmind.unbound_mega.compat.dyson;

import dev.modmind.unbound_mega_api.compat.DysonPort;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public final class DysonCubeAdapter implements DysonPort {
    private static final String GLOBAL = "unbound_mega:global";
    private static final String WORLD = "com.buuz135.dysoncubeproject.world.";
    private final SavedData data;
    private final Map<String, Object> spheres;
    private final Constructor<?> sphereConstructor;
    private final Method readPanels;
    private final Method writePanels;
    private final Method readBeams;
    private final Method writeBeams;

    @SuppressWarnings("unchecked")
    public DysonCubeAdapter(MinecraftServer server) {
        try {
            var storage = Class.forName(WORLD + "DysonSphereProgressSavedData").asSubclass(SavedData.class);
            var sphere = Class.forName(WORLD + "DysonSphereStructure");
            sphereConstructor = sphere.getConstructor();
            readPanels = sphere.getMethod("getSolarPanels");
            writePanels = sphere.getMethod("setSolarPanels", int.class);
            readBeams = sphere.getMethod("getBeams");
            writeBeams = sphere.getMethod("setBeams", int.class);
            data = storage.cast(storage.getMethod("get", Level.class).invoke(null, server.overworld()));
            spheres = (Map<String, Object>) storage.getMethod("getSpheres").invoke(data);
        } catch (ReflectiveOperationException | ClassCastException error) {
            throw new IllegalStateException("Incompatible Dyson Cube Project storage API", error);
        }
    }

    private long read(String key, Method getter) {
        Object sphere = spheres.get(key);
        if (sphere == null) return 0;
        try {
            return (int) getter.invoke(sphere);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot read DCP sphere " + key, error);
        }
    }

    private void write(String key, Method setter, long value) {
        if (value < 0 || value > Integer.MAX_VALUE) throw new IllegalArgumentException("DCP count out of range");
        try {
            Object sphere = spheres.get(key);
            if (sphere == null) sphere = sphereConstructor.newInstance();
            setter.invoke(sphere, (int) value);
            spheres.putIfAbsent(key, sphere);
            data.setDirty();
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot write DCP sphere " + key, error);
        }
    }

    @Override public long solarSails() {
        return total(readPanels);
    }

    @Override public void setSolarSails(long value) {
        write(GLOBAL, writePanels, value);
    }

    // DCP keeps a separate sphere per native owner. Read every sphere once, without
    // creating subscriptions or mutating a native owner's construction progress.
    private long total(Method getter) {
        long count = 0;
        for (String key : spheres.keySet()) count += Math.max(0, read(key, getter));
        return count;
    }

    @Override public long nodeProgress(ResourceLocation node) {
        if (dev.modmind.unbound_mega.core.type.DysonRing.ID.equals(node)) return total(readBeams);
        return read(GLOBAL + "/" + node, readBeams);
    }

    @Override public void setNodeProgress(ResourceLocation node, long value) {
        write(GLOBAL + "/" + node, writeBeams, value);
    }
}
