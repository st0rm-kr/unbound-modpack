package dev.modmind.unbound_integration.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import dev.modmind.unbound_integration.compat.DysonRailEjectorCompatHelper;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix4f;
import org.slf4j.Logger;

/**
 * Iris/Sodium/Vanilla-compatible renderer for Dyson Cube Project's EM Rail Ejector.
 * Fixes three upstream visual issues:
 * 1. Replaces 2-vertex line pairs erroneously submitted to a QUADS custom shader RenderType
 *    with proper 4-vertex additive RenderType.lightning() ribbons/rings/beams that work
 *    under Iris shaderpacks (Complementary, Photon, Solas, Bliss) and Vanilla/Sodium alike.
 * 2. Tracks client-side firing timestamps on lastExecution change so client/server gameTime
 *    drift never skips or clips the discharge beam & projectile animation.
 * 3. Uses smooth quadratic acceleration for the projectile + luminous comet tail so structural
 *    beams and solar sails are clearly visible launching into the sky.
 */
public final class DysonRailEjectorRenderHelper {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final float FIRE_DURATION = 30.0f;
    private static final float RING_DURATION = 12.0f;
    private static final float CHARGE_WINDOW = 85.0f;

    private static volatile boolean modelsInit;
    private static Field baseModelField;
    private static Field gunModelField;
    private static Field projectileModelField;

    private static final Map<BlockPos, FireTracker> FIRE_TRACKERS = new ConcurrentHashMap<>();

    private static final class FireTracker {
        long lastServerExecution;
        float clientStartTime;
        boolean hasFired;
    }

    private DysonRailEjectorRenderHelper() {}

    private static void ensureModels() {
        if (modelsInit) {
            return;
        }
        synchronized (DysonRailEjectorRenderHelper.class) {
            if (modelsInit) {
                return;
            }
            try {
                Class<?> modelsClass = Class.forName("com.buuz135.dysoncubeproject.client.DCPExtraModels");
                baseModelField = modelsClass.getField("EM_RAILEJECTOR_BASE");
                gunModelField = modelsClass.getField("EM_RAILEJECTOR_GUN");
                projectileModelField = modelsClass.getField("EM_RAILEJECTOR_PROJECTILE");
            } catch (Throwable t) {
                LOGGER.warn("[UnboundDysonFix] Failed to resolve DCPExtraModels fields", t);
            } finally {
                modelsInit = true;
            }
        }
    }

    private static BakedModel readModel(Field field) {
        if (field == null) {
            return null;
        }
        try {
            return (BakedModel) field.get(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean renderRailEjector(
            BlockEntity tile,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay) {
        ensureModels();
        BakedModel baseModel = readModel(baseModelField);
        BakedModel gunModel = readModel(gunModelField);
        if (baseModel == null || gunModel == null) {
            return false;
        }

        ModelBlockRenderer modelRenderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        float yaw = DysonRailEjectorCompatHelper.getCurrentYaw(tile);
        float pitch = DysonRailEjectorCompatHelper.getCurrentPitch(tile);

        poseStack.pushPose();
        // 1. Base structure
        modelRenderer.renderModel(
                poseStack.last(),
                bufferSource.getBuffer(RenderType.solid()),
                null,
                baseModel,
                1.0f, 1.0f, 1.0f,
                packedLight, packedOverlay);

        // 2. Native turret pivot & yaw/pitch orientation (exact match to EMRailEjectorRender)
        poseStack.translate(0.0, 2.5, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0f));
        poseStack.translate(1.0f, 0.0f, 0.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0f));
        poseStack.mulPose(Axis.ZP.rotationDegrees(90.0f));
        poseStack.rotateAround(Axis.XP.rotationDegrees(360.0f - yaw), 0.0f, 0.5f, 0.5f);
        poseStack.rotateAround(Axis.ZP.rotationDegrees(360.0f - pitch), 0.0f, 0.5f, 0.5f);

        // 3. Rotating railgun barrel
        modelRenderer.renderModel(
                poseStack.last(),
                bufferSource.getBuffer(RenderType.solid()),
                null,
                gunModel,
                1.0f, 1.0f, 1.0f,
                packedLight, packedOverlay);

        Level level = tile.getLevel();
        if (level != null) {
            float time = level.getGameTime() + partialTick;
            float maxProgress = DysonRailEjectorCompatHelper.getMaxProgress(tile);
            float progress = DysonRailEjectorCompatHelper.getProgress(tile);

            // 4. Charging electric plasma arcs & breech energy buildup along the barrel (+X axis)
            float chargeStart = Math.max(0.0f, maxProgress - CHARGE_WINDOW);
            if (progress > 0.0f && progress >= chargeStart) {
                float chargeNorm = Mth.clamp((progress - chargeStart) / Math.max(1.0f, CHARGE_WINDOW), 0.0f, 1.0f);
                renderChargingArcs(poseStack, bufferSource, time, chargeNorm);
            }

            // 5. Firing animation (beam + muzzle shockwave rings + accelerating projectile + comet trail)
            float fireElapsed = resolveFireElapsed(tile, level, time);
            if (fireElapsed >= 0.0f && fireElapsed < FIRE_DURATION) {
                float t = Mth.clamp(fireElapsed / FIRE_DURATION, 0.0f, 1.0f);
                renderFiringBeam(poseStack, bufferSource, time, t);
                if (fireElapsed < RING_DURATION) {
                    renderShockwaveRings(poseStack, bufferSource, fireElapsed / RING_DURATION);
                }
                BakedModel projectileModel = readModel(projectileModelField);
                renderProjectileAndTrail(poseStack, bufferSource, modelRenderer, projectileModel, packedOverlay, t);
            }
        }

        poseStack.popPose();
        return true;
    }

    private static float resolveFireElapsed(BlockEntity tile, Level level, float clientTime) {
        long lastExec = DysonRailEjectorCompatHelper.getLastExecution(tile);
        if (lastExec <= 0L) {
            return -1.0f;
        }
        if (FIRE_TRACKERS.size() > 256) {
            FIRE_TRACKERS.clear();
        }
        BlockPos key = tile.getBlockPos().immutable();
        FireTracker tracker = FIRE_TRACKERS.computeIfAbsent(key, p -> {
            FireTracker ft = new FireTracker();
            ft.lastServerExecution = lastExec;
            long diff = level.getGameTime() - lastExec;
            if (diff >= 0L && diff < (long) FIRE_DURATION) {
                ft.clientStartTime = clientTime - diff;
                ft.hasFired = true;
            }
            return ft;
        });

        if (lastExec != tracker.lastServerExecution) {
            tracker.lastServerExecution = lastExec;
            tracker.clientStartTime = clientTime;
            tracker.hasFired = true;
        }
        if (!tracker.hasFired) {
            return -1.0f;
        }
        float elapsed = clientTime - tracker.clientStartTime;
        if (elapsed < 0.0f) {
            tracker.clientStartTime = clientTime;
            return 0.0f;
        }
        return elapsed;
    }

    private static void renderChargingArcs(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float time,
            float chargeNorm) {
        float intensity = 0.25f + 0.75f * chargeNorm * chargeNorm;
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());

        poseStack.pushPose();
        poseStack.translate(0.12, 0.45, 0.5);
        Matrix4f mat = poseStack.last().pose();

        // Inner glowing rail charge core growing down the barrel
        float coreLen = 0.35f + 1.95f * chargeNorm;
        float coreHalf = 0.03f + 0.055f * intensity;
        float coreAlpha = 0.30f + 0.55f * intensity;
        drawCrossedBeam(vc, mat, 0.15f, coreLen, coreHalf, 0.45f, 0.92f, 1.0f, coreAlpha);
        drawCrossedBeam(vc, mat, 0.15f, coreLen, coreHalf * 0.45f, 1.0f, 1.0f, 1.0f, Math.min(1.0f, coreAlpha + 0.15f));

        // 6 crackling helical plasma ribbons around the rail barrel
        int strands = 6;
        int steps = Math.max(3, (int) (14 * chargeNorm));
        float stepLen = 0.14f;
        float baseRadius = 0.44f + 0.04f * Mth.sin(time * 0.5f);
        float ribbonHalfWidth = 0.022f + 0.020f * intensity;
        float arcAlpha = 0.35f + 0.55f * intensity;

        for (int s = 0; s < strands; s++) {
            float baseAngle = (float) (s * (Math.PI * 2.0 / strands));
            for (int seg = 0; seg < steps; seg++) {
                float x0 = 0.15f + seg * stepLen;
                float x1 = x0 + stepLen;
                float phase0 = time * 0.85f + s * 2.3f + seg * 0.9f;
                float phase1 = time * 0.85f + s * 2.3f + (seg + 1) * 0.9f;

                float a0 = baseAngle + 0.22f * Mth.sin(phase0);
                float a1 = baseAngle + 0.22f * Mth.sin(phase1);
                float r0 = baseRadius + 0.07f * Mth.cos(phase0 * 1.3f);
                float r1 = baseRadius + 0.07f * Mth.cos(phase1 * 1.3f);

                float y0 = Mth.cos(a0) * r0;
                float z0 = Mth.sin(a0) * r0;
                float y1 = Mth.cos(a1) * r1;
                float z1 = Mth.sin(a1) * r1;

                // Tangential width offset perpendicular to radius
                float ty = -Mth.sin(a0) * ribbonHalfWidth;
                float tz = Mth.cos(a0) * ribbonHalfWidth;

                float flicker = 0.7f + 0.3f * Mth.sin(time * 3.1f + s * 5.0f + seg * 3.7f);
                float cr = 0.35f + 0.55f * intensity * flicker;
                float cg = 0.88f + 0.12f * intensity;
                float cb = 1.0f;
                float ca = Mth.clamp(arcAlpha * flicker, 0.1f, 0.95f);

                emitDoubleSidedQuad(
                        vc, mat,
                        x0, y0 - ty, z0 - tz,
                        x1, y1 - ty, z1 - tz,
                        x1, y1 + ty, z1 + tz,
                        x0, y0 + ty, z0 + tz,
                        cr, cg, cb, ca);
            }
        }

        poseStack.popPose();
    }

    private static void renderFiringBeam(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float time,
            float t) {
        float fade = 1.0f - t;
        float fadePow = fade * fade;
        float pulse = 0.9f + 0.1f * Mth.sin(time * 2.5f);
        float beamLen = 180.0f * Mth.clamp(t * 6.0f, 0.25f, 1.0f) * (0.4f + 0.6f * fade);
        float innerHalf = (0.07f + 0.11f * fadePow) * pulse;
        float outerHalf = (0.18f + 0.26f * fade) * pulse;

        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());

        poseStack.pushPose();
        poseStack.translate(0.12, 0.45, 0.5);
        Matrix4f mat = poseStack.last().pose();

        // Outer cyan-blue plasma sheath
        drawCrossedBeam(vc, mat, 0.35f, beamLen, outerHalf, 0.18f, 0.82f, 1.0f, 0.55f * fade);
        // Inner white-hot core
        drawCrossedBeam(vc, mat, 0.25f, beamLen, innerHalf, 0.92f, 0.98f, 1.0f, 0.95f * fade);

        poseStack.popPose();
    }

    private static void renderShockwaveRings(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float ringT) {
        float fade = 1.0f - ringT;
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());

        poseStack.pushPose();
        poseStack.translate(0.12, 0.45, 0.5);
        Matrix4f mat = poseStack.last().pose();

        int rings = 5;
        int segments = 24;
        float ringThickness = 0.08f * (0.5f + 0.5f * fade);
        float alpha = 0.80f * fade;

        for (int r = 0; r < rings; r++) {
            float x = 0.55f + r * 0.65f + ringT * 1.4f;
            float radius = 0.28f + ringT * (0.65f + r * 0.12f);
            float innerR = Math.max(0.05f, radius - ringThickness);

            for (int i = 0; i < segments; i++) {
                double a0 = (Math.PI * 2.0 * i) / segments;
                double a1 = (Math.PI * 2.0 * (i + 1)) / segments;
                float c0 = (float) Math.cos(a0);
                float s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1);
                float s1 = (float) Math.sin(a1);

                emitDoubleSidedQuad(
                        vc, mat,
                        x, c0 * innerR, s0 * innerR,
                        x, c0 * radius, s0 * radius,
                        x, c1 * radius, s1 * radius,
                        x, c1 * innerR, s1 * innerR,
                        0.45f, 0.95f, 1.0f, alpha);
            }
        }

        poseStack.popPose();
    }

    private static void renderProjectileAndTrail(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ModelBlockRenderer modelRenderer,
            BakedModel projectileModel,
            int packedOverlay,
            float t) {
        // Smooth quadratic launch so the structural beam / solar sail is clearly visible exiting the barrel
        float dist = 1.4f + 24.0f * t + 260.0f * t * t;
        float fade = 1.0f - t * 0.7f;

        poseStack.pushPose();
        poseStack.translate(0.75 + dist, -0.1, 0.0);

        if (projectileModel != null) {
            modelRenderer.renderModel(
                    poseStack.last(),
                    bufferSource.getBuffer(RenderType.solid()),
                    null,
                    projectileModel,
                    1.0f, 1.0f, 1.0f,
                    LightTexture.FULL_BRIGHT, packedOverlay);
        }

        // Bright glowing comet shell + wake behind the projectile
        poseStack.translate(-0.55, 0.55, 0.5);
        Matrix4f mat = poseStack.last().pose();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());
        float trailLen = 3.5f + 16.0f * t;
        drawCrossedBeam(vc, mat, -trailLen, 0.6f, 0.24f * fade, 0.35f, 0.92f, 1.0f, 0.75f * fade);
        drawCrossedBeam(vc, mat, -trailLen * 0.55f, 0.7f, 0.12f * fade, 1.0f, 1.0f, 1.0f, 0.95f * fade);

        poseStack.popPose();
    }

    private static void drawCrossedBeam(
            VertexConsumer vc,
            Matrix4f mat,
            float x0,
            float x1,
            float halfWidth,
            float r,
            float g,
            float b,
            float a) {
        // Horizontal plane (XY)
        emitDoubleSidedQuad(
                vc, mat,
                x0, -halfWidth, 0.0f,
                x1, -halfWidth, 0.0f,
                x1, halfWidth, 0.0f,
                x0, halfWidth, 0.0f,
                r, g, b, a);
        // Vertical plane (XZ)
        emitDoubleSidedQuad(
                vc, mat,
                x0, 0.0f, -halfWidth,
                x1, 0.0f, -halfWidth,
                x1, 0.0f, halfWidth,
                x0, 0.0f, halfWidth,
                r, g, b, a);
    }

    private static void emitDoubleSidedQuad(
            VertexConsumer vc,
            Matrix4f mat,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float r, float g, float b, float a) {
        // Front face
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
        // Back face (ensures visibility even if shaderpack enables backface culling)
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
    }
}
