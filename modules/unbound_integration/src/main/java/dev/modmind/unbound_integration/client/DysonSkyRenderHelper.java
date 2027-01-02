package dev.modmind.unbound_integration.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.slf4j.Logger;

/**
 * Iris/Sodium/Vanilla-compatible sky renderer for Dyson Cube Project.
 * Fixes three upstream issues in SkyRender:
 * 1. Replaces the custom core shader RenderType (HOLO_HEX) that Iris shaderpacks ignore/overwrite
 *    with Iris-safe additive RenderType.lightning() geometric hex-grid ribbons + holographic veil.
 * 2. Fixes the upstream buffer flush mismatch (writing to holoHex() while flushing dysonSun())
 *    and renders at Stage.AFTER_WEATHER so depth testing cleanly occludes behind terrain/buildings
 *    while preserving shader bloom & sun alignment in Complementary, Photon, Solas, and Bliss.
 * 3. Reads the active Iris shaderpack's sunPathRotation so the Dyson Cube shield stays aligned
 *    with the tilted shader sun (e.g. -40 deg in ComplementaryUnbound) as well as Vanilla (0 deg).
 * Keeps the exact linear progression curve (solarPanels / MAX_SOLAR_PANELS, or 1.0 when
 * SHOW_AT_MAX_PROGRESS is enabled).
 */
public final class DysonSkyRenderHelper {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final float SQRT3 = 1.7320508f;

    private static volatile boolean dcpInit;
    private static Field progressDataField;
    private static Method getSubscribedPlayersMethod;
    private static Method getSpheresMethod;
    private static Method getProgressMethod;
    private static Field showAtMaxProgressField;

    private static volatile boolean irisInit;
    private static Method irisGetPipelineManagerMethod;
    private static Method irisGetPipelineNullableMethod;
    private static Method irisGetSunPathRotationMethod;

    private static float lastLoggedProgress = -2.0f;
    private static float lastLoggedSunRot = Float.NaN;

    private DysonSkyRenderHelper() {}

    private static void ensureDcpReflection() {
        if (dcpInit) {
            return;
        }
        synchronized (DysonSkyRenderHelper.class) {
            if (dcpInit) {
                return;
            }
            try {
                Class<?> clientSphereClass = Class.forName("com.buuz135.dysoncubeproject.world.ClientDysonSphere");
                progressDataField = clientSphereClass.getField("DYSON_SPHERE_PROGRESS");

                Class<?> savedDataClass = Class.forName("com.buuz135.dysoncubeproject.world.DysonSphereProgressSavedData");
                getSubscribedPlayersMethod = savedDataClass.getMethod("getSubscribedPlayers");
                getSpheresMethod = savedDataClass.getMethod("getSpheres");

                Class<?> structureClass = Class.forName("com.buuz135.dysoncubeproject.world.DysonSphereStructure");
                getProgressMethod = structureClass.getMethod("getProgress");

                Class<?> configClass = Class.forName("com.buuz135.dysoncubeproject.Config");
                showAtMaxProgressField = configClass.getField("SHOW_AT_MAX_PROGRESS");
            } catch (Throwable t) {
                LOGGER.warn("[UnboundDysonSky] Failed to resolve Dyson Cube Project sky reflection targets", t);
            } finally {
                dcpInit = true;
            }
        }
    }

    private static void ensureIrisReflection() {
        if (irisInit) {
            return;
        }
        synchronized (DysonSkyRenderHelper.class) {
            if (irisInit) {
                return;
            }
            try {
                Class<?> irisClass = Class.forName("net.irisshaders.iris.Iris");
                irisGetPipelineManagerMethod = irisClass.getMethod("getPipelineManager");
                Class<?> managerClass = Class.forName("net.irisshaders.iris.pipeline.PipelineManager");
                irisGetPipelineNullableMethod = managerClass.getMethod("getPipelineNullable");
                Class<?> pipelineClass = Class.forName("net.irisshaders.iris.pipeline.IrisRenderingPipeline");
                irisGetSunPathRotationMethod = pipelineClass.getMethod("getSunPathRotation");
            } catch (Throwable ignored) {
                // Iris not present or different pipeline layout -> fallback to 0.0f sunPathRotation
            } finally {
                irisInit = true;
            }
        }
    }

    private static float resolveSunPathRotation() {
        ensureIrisReflection();
        if (irisGetPipelineManagerMethod == null || irisGetPipelineNullableMethod == null
                || irisGetSunPathRotationMethod == null) {
            return 0.0f;
        }
        try {
            Object manager = irisGetPipelineManagerMethod.invoke(null);
            if (manager == null) {
                return 0.0f;
            }
            Object pipeline = irisGetPipelineNullableMethod.invoke(manager);
            if (pipeline == null || !irisGetSunPathRotationMethod.getDeclaringClass().isInstance(pipeline)) {
                return 0.0f;
            }
            return ((Number) irisGetSunPathRotationMethod.invoke(pipeline)).floatValue();
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    private static float resolveLinearProgress(Minecraft mc) {
        ensureDcpReflection();
        if (progressDataField == null || getSubscribedPlayersMethod == null
                || getSpheresMethod == null || getProgressMethod == null) {
            return -1.0f;
        }
        try {
            boolean showMax = showAtMaxProgressField != null && showAtMaxProgressField.getBoolean(null);
            Object progressData = progressDataField.get(null);
            if (progressData == null) {
                return showMax ? 1.0f : -1.0f;
            }
            @SuppressWarnings("unchecked")
            Map<String, String> subscribed = (Map<String, String>) getSubscribedPlayersMethod.invoke(progressData);
            @SuppressWarnings("unchecked")
            Map<String, Object> spheres = (Map<String, Object>) getSpheresMethod.invoke(progressData);
            if (subscribed == null || spheres == null) {
                return showMax ? 1.0f : -1.0f;
            }
            String selfUuid = mc.player.getStringUUID();
            String ownerUuid = subscribed.getOrDefault(selfUuid, selfUuid);
            Object sphere = spheres.get(ownerUuid);
            if (sphere == null) {
                return showMax ? 1.0f : -1.0f;
            }
            if (showMax) {
                return 1.0f;
            }
            double rawProgress = ((Number) getProgressMethod.invoke(sphere)).doubleValue();
            return Mth.clamp((float) rawProgress, 0.0f, 1.0f);
        } catch (Throwable ignored) {
            return -1.0f;
        }
    }

    public static void renderDysonSky(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return;
        }
        if (level.isRainingAt(mc.player.getOnPos())) {
            return;
        }

        float progress = resolveLinearProgress(mc);
        if (progress <= 1.0e-7f) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float rainFade = 1.0f - Mth.clamp(level.getRainLevel(partialTick), 0.0f, 1.0f);
        if (rainFade <= 0.01f) {
            return;
        }

        float skyAngleDeg = level.getTimeOfDay(partialTick) * 360.0f;
        float sunPathRotation = resolveSunPathRotation();

        // Exact celestial sun world direction matching Iris CelestialUniforms & Vanilla LevelRenderer
        Matrix4f sunCheckMat = new Matrix4f()
                .rotate(Axis.YP.rotationDegrees(-90.0f))
                .rotate(Axis.ZP.rotationDegrees(sunPathRotation))
                .rotate(Axis.XP.rotationDegrees(skyAngleDeg));
        Vector4f sunDir = sunCheckMat.transform(new Vector4f(0.0f, 1.0f, 0.0f, 0.0f));
        float horizonFade = Mth.clamp((sunDir.y + 0.14f) / 0.24f, 0.0f, 1.0f);
        if (horizonFade <= 0.01f) {
            return;
        }

        float alpha = rainFade * horizonFade;

        if (Math.abs(progress - lastLoggedProgress) > 0.0005f
                || Float.isNaN(lastLoggedSunRot)
                || Math.abs(sunPathRotation - lastLoggedSunRot) > 0.1f) {
            lastLoggedProgress = progress;
            lastLoggedSunRot = sunPathRotation;
            LOGGER.info("[UnboundDysonSky] Rendering Dyson sky: progress={}, sunPathRotation={}, skyAngleDeg={}",
                    String.format("%.4f", progress), sunPathRotation, String.format("%.1f", skyAngleDeg));
        }

        // Place behind all loaded terrain chunks while staying safely inside the far clip plane
        float farClip = Math.max(256.0f, mc.gameRenderer.getDepthFar());
        float renderBlocks = mc.options.getEffectiveRenderDistance() * 16.0f;
        float dist = Math.min(farClip * 0.85f, Math.max(renderBlocks + 48.0f, 310.0f));
        // Preserve exact upstream angular size (30.0 / 310.0)
        float halfSize = 30.0f * (dist / 310.0f);
        float fullWidth = halfSize * 2.0f;
        float coveredWidth = fullWidth * progress;
        float xMin = -halfSize;
        float xMax = xMin + coveredWidth;
        float yMin = -halfSize;
        float yMax = halfSize;

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        float time = (level.getGameTime() % 100000L + partialTick) / 20.0f;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0f));
        poseStack.mulPose(Axis.ZP.rotationDegrees(sunPathRotation));
        poseStack.mulPose(Axis.XP.rotationDegrees(skyAngleDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
        poseStack.translate(0.0f, 0.0f, -dist);

        Matrix4f mat = poseStack.last().pose();
        // Use alpha-blended POSITION_COLOR RenderType (NO_CULL, LEQUAL_DEPTH_TEST, COLOR_WRITE,
        // no depth write). Maps to Iris gbuffers_basic without beaconbeam fog-discard, and truly
        // eclipses the pure-white/HDR sun unlike additive lightning().
        RenderType renderType = RenderType.debugStructureQuads();
        VertexConsumer vc = bufferSource.getBuffer(renderType);

        // 1. Dark metallic obsidian-blue Dyson collector shell eclipsing the covered sun region
        emitQuad(vc, mat, xMin, yMin, xMax, yMax, 0.05f, 0.14f, 0.25f, 0.80f * alpha);

        // 2. Subtle animated holographic cyan scanline sweep across the Dyson shell
        int scanBands = 5;
        float scanThickness = halfSize * 0.028f;
        for (int i = 0; i < scanBands; i++) {
            float frac = Mth.positiveModulo((float) i / scanBands + time * 0.07f, 1.0f);
            float sy = yMin + frac * fullWidth;
            float y0 = Math.max(yMin, sy - scanThickness);
            float y1 = Math.min(yMax, sy + scanThickness);
            if (y1 > y0) {
                float scanPulse = 0.5f + 0.5f * Mth.sin(time * 2.2f + i * 1.7f);
                emitQuad(vc, mat, xMin, y0, xMax, y1, 0.22f, 0.82f, 0.98f, (0.14f + 0.10f * scanPulse) * alpha);
            }
        }

        // 3. Crisp geometric flat-top hexagonal honeycomb lattice clipped to [xMin, xMax] x [yMin, yMax]
        float hexR = halfSize * 0.175f;
        float dx = 1.5f * hexR;
        float dy = SQRT3 * hexR;
        float lineHalfWidth = halfSize * 0.015f;
        int colMin = (int) Math.floor((xMin - hexR) / dx) - 1;
        int colMax = (int) Math.ceil((xMax + hexR) / dx) + 1;
        int rowMin = (int) Math.floor((yMin - dy) / dy) - 1;
        int rowMax = (int) Math.ceil((yMax + dy) / dy) + 1;

        for (int col = colMin; col <= colMax; col++) {
            float cx = col * dx;
            if (cx - hexR > xMax || cx + hexR < xMin) {
                continue;
            }
            float yOffset = ((col & 1) != 0) ? (dy * 0.5f) : 0.0f;
            for (int row = rowMin; row <= rowMax; row++) {
                float cy = row * dy + yOffset;
                if (cy - hexR > yMax || cy + hexR < yMin) {
                    continue;
                }
                float cellHash = Mth.sin(col * 12.9898f + row * 78.233f) * 43758.5453f;
                float cellPhase = (cellHash - (float) Math.floor(cellHash)) * 6.283185f;
                float pulse = 0.65f + 0.35f * Mth.sin(time * 1.85f + cellPhase);
                float edgeAlpha = (0.65f + 0.30f * pulse) * alpha;

                for (int e = 0; e < 6; e++) {
                    double a0 = Math.toRadians(60.0 * e);
                    double a1 = Math.toRadians(60.0 * (e + 1));
                    float ex0 = cx + (float) Math.cos(a0) * hexR;
                    float ey0 = cy + (float) Math.sin(a0) * hexR;
                    float ex1 = cx + (float) Math.cos(a1) * hexR;
                    float ey1 = cy + (float) Math.sin(a1) * hexR;
                    emitClippedRibbon(vc, mat, ex0, ey0, ex1, ey1, lineHalfWidth,
                            xMin, yMin, xMax, yMax,
                            0.30f, 0.94f, 1.0f, edgeAlpha);
                }
            }
        }

        // 4. Outer Dyson structural frame along completed perimeter
        float frameW = halfSize * 0.032f;
        float frameAlpha = 0.94f * alpha;
        // Left vertical structural rail
        emitQuad(vc, mat, xMin, yMin, Math.min(xMax, xMin + frameW), yMax, 0.40f, 0.95f, 1.0f, frameAlpha);
        // Top & bottom horizontal structural rails across completed span
        emitQuad(vc, mat, xMin, yMax - frameW, xMax, yMax, 0.40f, 0.95f, 1.0f, frameAlpha);
        emitQuad(vc, mat, xMin, yMin, xMax, yMin + frameW, 0.40f, 0.95f, 1.0f, frameAlpha);
        // Right border: golden plasma construction frontier while building, cyan structural rail at 100%
        if (progress < 0.9999f) {
            float frontierPulse = 0.78f + 0.22f * Mth.sin(time * 5.0f);
            float fw = Math.min(coveredWidth, frameW * 1.25f);
            emitQuad(vc, mat, xMax - fw, yMin, xMax, yMax,
                    1.0f, 0.84f, 0.30f, Math.min(1.0f, 0.98f * frontierPulse * alpha));
        } else {
            emitQuad(vc, mat, xMax - frameW, yMin, xMax, yMax, 0.40f, 0.95f, 1.0f, frameAlpha);
        }

        poseStack.popPose();
        bufferSource.endBatch(renderType);
    }

    private static void emitQuad(
            VertexConsumer vc, Matrix4f mat,
            float x0, float y0, float x1, float y1,
            float r, float g, float b, float a) {
        if (x1 <= x0 || y1 <= y0 || a <= 0.001f) {
            return;
        }
        vc.addVertex(mat, x0, y1, 0.0f).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, 0.0f).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y0, 0.0f).setColor(r, g, b, a);
        vc.addVertex(mat, x0, y0, 0.0f).setColor(r, g, b, a);
    }

    private static void emitClippedRibbon(
            VertexConsumer vc, Matrix4f mat,
            float x0, float y0, float x1, float y1, float halfWidth,
            float minX, float minY, float maxX, float maxY,
            float r, float g, float b, float a) {
        // Liang-Barsky 2D line clipping to [minX, maxX] x [minY, maxY]
        float dx = x1 - x0;
        float dy = y1 - y0;
        float t0 = 0.0f;
        float t1 = 1.0f;
        float[] p = {-dx, dx, -dy, dy};
        float[] q = {x0 - minX, maxX - x0, y0 - minY, maxY - y0};
        for (int i = 0; i < 4; i++) {
            if (Math.abs(p[i]) < 1.0e-6f) {
                if (q[i] < 0.0f) {
                    return;
                }
            } else {
                float t = q[i] / p[i];
                if (p[i] < 0.0f) {
                    if (t > t1) return;
                    if (t > t0) t0 = t;
                } else {
                    if (t < t0) return;
                    if (t < t1) t1 = t;
                }
            }
        }
        if (t1 <= t0) {
            return;
        }
        float cx0 = x0 + t0 * dx;
        float cy0 = y0 + t0 * dy;
        float cx1 = x0 + t1 * dx;
        float cy1 = y0 + t1 * dy;
        float segDx = cx1 - cx0;
        float segDy = cy1 - cy0;
        float len = Mth.sqrt(segDx * segDx + segDy * segDy);
        if (len < 1.0e-4f) {
            return;
        }
        float nx = (-segDy / len) * halfWidth;
        float ny = (segDx / len) * halfWidth;

        vc.addVertex(mat, cx0 - nx, cy0 - ny, 0.0f).setColor(r, g, b, a);
        vc.addVertex(mat, cx0 + nx, cy0 + ny, 0.0f).setColor(r, g, b, a);
        vc.addVertex(mat, cx1 + nx, cy1 + ny, 0.0f).setColor(r, g, b, a);
        vc.addVertex(mat, cx1 - nx, cy1 - ny, 0.0f).setColor(r, g, b, a);
    }
}
