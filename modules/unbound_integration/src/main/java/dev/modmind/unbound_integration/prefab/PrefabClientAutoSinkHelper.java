package dev.modmind.unbound_integration.prefab;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Client-only auto-sink helper for underground Prefab Custom Addon blueprints.
 * Isolated from PrefabUndergroundSupport so dedicated servers never load net.minecraft.client.Minecraft.
 */
public final class PrefabClientAutoSinkHelper {
    private static volatile Field guiCurrentConstructionField;
    private static volatile Field guiCurrentOpenPosField;
    private static volatile Method constructionGetIdMethod;

    private PrefabClientAutoSinkHelper() {}

    public static BlockPos adjustClientPreviewPos(BlockPos previewPos) {
        if (previewPos == null) return null;
        try {
            String id = readCurrentGuiConstructionId();
            int sink = PrefabUndergroundSupport.getSinkDepth(id);
            if (sink <= 0) return previewPos;

            Level level = Minecraft.getInstance().level;
            int minSafeY = level != null ? level.getMinBuildHeight() + 1 : -63;
            int targetY = Math.max(minSafeY, previewPos.getY() - sink);
            BlockPos adjusted = new BlockPos(previewPos.getX(), targetY, previewPos.getZ());
            PrefabUndergroundSupport.LOGGER.info(
                    "[UnboundPrefab] Auto-sunk 3D preview for '{}' from Y={} to Y={} (sink={})",
                    id, previewPos.getY(), targetY, sink
            );
            return adjusted;
        } catch (Throwable t) {
            PrefabUndergroundSupport.LOGGER.warn("[UnboundPrefab] Failed to auto-sink preview pos: {}", t.toString());
            return previewPos;
        }
    }

    public static void adjustClientGuiOpenPos() {
        try {
            String id = readCurrentGuiConstructionId();
            int sink = PrefabUndergroundSupport.getSinkDepth(id);
            if (sink <= 0) return;

            Field openPosField = getGuiCurrentOpenPosField();
            if (openPosField == null) return;
            Object current = openPosField.get(null);
            if (!(current instanceof BlockPos pos)) return;

            Level level = Minecraft.getInstance().level;
            int minSafeY = level != null ? level.getMinBuildHeight() + 1 : -63;
            int targetY = Math.max(minSafeY, pos.getY() - sink);
            BlockPos adjusted = new BlockPos(pos.getX(), targetY, pos.getZ());
            openPosField.set(null, adjusted);
            PrefabUndergroundSupport.LOGGER.info(
                    "[UnboundPrefab] Auto-sunk GUI openPos for '{}' from Y={} to Y={} (sink={})",
                    id, pos.getY(), targetY, sink
            );
        } catch (Throwable t) {
            PrefabUndergroundSupport.LOGGER.warn("[UnboundPrefab] Failed to auto-sink GUI openPos: {}", t.toString());
        }
    }

    private static String readCurrentGuiConstructionId() throws Exception {
        Field cf = guiCurrentConstructionField;
        if (cf == null) {
            Class<?> guiClass = Class.forName("com.prefab.addon.client.gui.CustomStructureGui");
            cf = guiClass.getDeclaredField("currentConstruction");
            cf.setAccessible(true);
            guiCurrentConstructionField = cf;
        }
        Object info = cf.get(null);
        if (info == null) return "";
        Method getId = constructionGetIdMethod;
        if (getId == null) {
            getId = info.getClass().getMethod("getId");
            getId.setAccessible(true);
            constructionGetIdMethod = getId;
        }
        Object res = getId.invoke(info);
        return res instanceof String s ? s : "";
    }

    private static Field getGuiCurrentOpenPosField() throws Exception {
        Field f = guiCurrentOpenPosField;
        if (f == null) {
            Class<?> guiClass = Class.forName("com.prefab.addon.client.gui.CustomStructureGui");
            f = guiClass.getDeclaredField("currentOpenPos");
            f.setAccessible(true);
            guiCurrentOpenPosField = f;
        }
        return f;
    }
}
