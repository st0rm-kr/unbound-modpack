package dev.modmind.unbound_equipment.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.modmind.unbound_equipment.Station;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static dev.modmind.unbound_equipment.ModMindEntry.id;
import static java.lang.Math.*;

/**
 * P3: Hard-Sci-Fi Exosuit Refit & Upgrade Gantry Bay (Concept B Left).
 * Open 3.6-wide x 4.2-tall dark titanium gantry bay with overhead warm-gold plasma welder halo,
 * twin articulated assembly robotic arms, illuminated circular projection turntable,
 * rotating glowing cyan power-armor hologram, and 4 floating diagnostic screens.
 */
final class ProjectionRenderer implements BlockEntityRenderer<Station.Entity> {
    private static final ResourceLocation ATLAS = id("textures/machine/refit_atlas.png");
    private static final ResourceLocation EMISSIVE = id("textures/machine/refit_emissive.png");
    private static final float TILE_STEP = 0.25f;
    private static final float UV_PAD = 0.0025f;

    private static final int T_ARMOR      = 0;
    private static final int T_HULL       = 1;
    private static final int T_TRUSS      = 2;
    private static final int T_WINDOWS    = 3;
    private static final int T_BRASS      = 5;
    private static final int T_HAZARD     = 9;
    private static final int T_PLASMA     = 10;
    private static final int T_GLASS      = 11;
    private static final int T_SILVER     = 13;
    private static final int T_LIGHTSTRIP = 14;

    private static final int WHITE = 0xffffffff;
    private static final int COOL  = 0xffdce8f4;
    private static final int CYAN  = 0xff5ef2ff;
    private static final int AZURE = 0xff42c8ff;
    private static final int GOLD  = 0xffffc442;
    private static final Vector3f SUN = new Vector3f(0.45f, 0.80f, 0.39f).normalize();

    @Override
    public AABB getRenderBoundingBox(Station.Entity be) {
        return new AABB(be.getBlockPos()).inflate(4.5);
    }

    @Override
    public int getViewDistance() {
        return 144;
    }

    @Override
    public void render(Station.Entity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        double ticks = be.getLevel() != null ? be.getLevel().getGameTime() + (double) partial : partial;
        var solid = buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        var glow = buffers.getBuffer(RenderType.eyes(EMISSIVE));
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        var root = new Matrix4f(pose.last().pose());

        // 1. Sleek Armored Platform Deck + Circular Holographic Pedestal
        box(solid, glow, at(root, 0, 0.14, 0), 3.35, 0.28, 2.55, WHITE, T_HULL, light, overlay, false);
        box(solid, glow, at(root, 0, 0.28, 0), 3.05, 0.08, 2.25, WHITE, T_ARMOR, light, overlay, false);
        ring(solid, glow, root, 0.34, 0.92, 0.24, 0.18, 16, T_ARMOR, WHITE, light, overlay, false);
        ring(solid, glow, root, 0.44, 0.86, 0.08, 0.06, 16, T_LIGHTSTRIP, CYAN, light, overlay, true);
        ring(solid, glow, root, 0.36, 0.62, 0.06, 0.05, 16, T_LIGHTSTRIP, GOLD, light, overlay, true);

        // 2. Open 3.6-wide x 4.0-tall Cybernetic Gantry Arch Frame + Overhead Golden Welder Halo!
        for (int s = -1; s <= 1; s += 2) {
            box(solid, glow, at(root, s * 1.46, 1.98, -0.45), 0.36, 3.65, 0.48, WHITE, T_ARMOR, light, overlay, false);
            box(solid, glow, at(root, s * 1.46, 1.98, -0.45), 0.22, 3.35, 0.26, COOL, T_TRUSS, light, overlay, false);
            box(solid, glow, at(root, s * 1.26, 2.05, -0.45), 0.07, 2.45, 0.10, GOLD, T_LIGHTSTRIP, light, overlay, true);
            // Forward angled knee brace
            strut(solid, glow, root, new Vec3(s * 1.46, 0.28, 0.35), new Vec3(s * 1.46, 1.45, -0.45), 0.16, WHITE, T_HULL, light, overlay, false);
        }
        // Overhead heavy cross-beam + glowing warm-gold circular plasma welder halo (y = 3.55)
        box(solid, glow, at(root, 0, 3.82, -0.45), 3.35, 0.38, 0.52, WHITE, T_ARMOR, light, overlay, false);
        box(solid, glow, at(root, 0, 3.62, 0.0), 1.95, 0.16, 0.92, COOL, T_TRUSS, light, overlay, false);
        ring(solid, glow, root, 3.48, 0.92, 0.14, 0.14, 20, T_BRASS, WHITE, light, overlay, false);
        ring(solid, glow, root, 3.42, 0.92, 0.06, 0.06, 20, T_LIGHTSTRIP, GOLD, light, overlay, true);
        for (int i = 0; i < 8; i++) {
            double a = i * PI / 4.0 + ticks * 0.015;
            var emitter = new Matrix4f(root).translate((float)(cos(a) * 0.88), 3.32f, (float)(sin(a) * 0.88));
            box(solid, glow, emitter, 0.10, 0.20, 0.10, GOLD, T_LIGHTSTRIP, light, overlay, true);
        }

        // 3. Twin Articulated Robotic Assembly Arms Gently Scanning & Servicing the Hologram!
        for (int s = -1; s <= 1; s += 2) {
            double phase = ticks * 0.045 + (s > 0 ? 1.8 : 0.0);
            double s1 = 0.22 + 0.14 * sin(phase);
            double s2 = -1.15 - 0.18 * cos(phase * 1.2);
            var base = at(root, s * 1.28, 0.36, 0.38);
            box(solid, glow, base, 0.40, 0.34, 0.40, WHITE, T_HULL, light, overlay, false);
            var lower = new Matrix4f(base).translate(0, 0.16f, 0).rotateY((float)(s * -0.32)).rotateZ((float)(s * s1));
            box(solid, glow, at(lower, 0, 0.56, 0), 0.18, 1.08, 0.20, WHITE, T_ARMOR, light, overlay, false);
            var elbow = new Matrix4f(lower).translate(0, 1.06f, 0).rotateZ((float)(s * s2));
            box(solid, glow, at(elbow, 0, 0.48, 0), 0.14, 0.92, 0.15, COOL, T_SILVER, light, overlay, false);
            // Precision plasma welder nozzle tip
            box(solid, glow, at(elbow, 0, 0.98, 0), 0.09, 0.20, 0.09, CYAN, T_PLASMA, light, overlay, true);
        }

        // 4. Rotating Glowing Cyan Exosuit Power-Armor Hologram Projection at Center!
        var suit = new Matrix4f(root).translate(0, (float)(0.58 + 0.07 * sin(ticks * 0.07)), 0)
                .rotateY((float)(ticks * 0.028));
        // Holographic projection emitter cone from floor & halo
        box(solid, glow, at(root, 0, 1.65, 0), 0.10, 2.45, 0.10, 0x445ef2ff, T_PLASMA, light, overlay, true);
        // Sculpted Holographic Exosuit Silhouette (legs, torso, broad shoulder pauldrons, arms, visor helm!)
        for (int s = -1; s <= 1; s += 2) {
            box(solid, glow, at(suit, s * 0.18, 0.44, 0), 0.24, 0.86, 0.24, CYAN, T_PLASMA, light, overlay, true); // legs
            box(solid, glow, at(suit, s * 0.44, 1.32, 0), 0.22, 0.78, 0.22, AZURE, T_PLASMA, light, overlay, true); // arms
            box(solid, glow, at(suit, s * 0.48, 1.68, 0), 0.30, 0.26, 0.32, CYAN, T_LIGHTSTRIP, light, overlay, true); // pauldrons
        }
        box(solid, glow, at(suit, 0, 1.34, 0), 0.58, 0.92, 0.34, CYAN, T_PLASMA, light, overlay, true); // chestplate
        box(solid, glow, at(suit, 0, 1.48, 0.18), 0.22, 0.22, 0.06, WHITE, T_LIGHTSTRIP, light, overlay, true); // arc reactor core
        box(solid, glow, at(suit, 0, 2.02, 0), 0.40, 0.40, 0.40, CYAN, T_PLASMA, light, overlay, true); // helmet
        box(solid, glow, at(suit, 0, 2.04, 0.21), 0.30, 0.12, 0.04, WHITE, T_LIGHTSTRIP, light, overlay, true); // visor

        // 5. 4 Floating Holographic Diagnostic Telemetry Screens orbiting the suit!
        for (int i = 0; i < 4; i++) {
            double ang = (i < 2 ? -0.95 : 0.95) + (i % 2 == 0 ? -0.35 : 0.35);
            double sy = (i % 2 == 0 ? 2.15 : 1.25) + 0.05 * sin(ticks * 0.09 + i);
            var scr = new Matrix4f(root).rotateY((float)ang).translate(0, (float)sy, -0.92f);
            box(solid, glow, scr, 0.68, 0.46, 0.03, AZURE, T_WINDOWS, light, overlay, true);
            box(solid, glow, at(scr, 0, 0.24, 0), 0.70, 0.03, 0.04, CYAN, T_LIGHTSTRIP, light, overlay, true);
        }

        pose.popPose();
    }

    private static float u0(int tile) { return (tile & 3) * TILE_STEP + UV_PAD; }
    private static float v0(int tile) { return (tile >> 2) * TILE_STEP + UV_PAD; }
    private static float u1(int tile) { return ((tile & 3) + 1) * TILE_STEP - UV_PAD; }
    private static float v1(int tile) { return ((tile >> 2) + 1) * TILE_STEP - UV_PAD; }

    private static boolean hasEmissive(int tile) {
        return switch (tile) {
            case T_WINDOWS, T_BRASS, T_HAZARD, T_PLASMA, T_GLASS, T_LIGHTSTRIP -> true;
            default -> false;
        };
    }

    private static int shade(int color, float nx, float ny, float nz) {
        float d = nx * SUN.x + ny * SUN.y + nz * SUN.z;
        float gain = 0.54f + 0.46f * max(0f, d) + 0.08f * max(0f, -ny);
        int a = (color >>> 24) & 255;
        int r = min(255, (int)(((color >> 16) & 255) * gain));
        int g = min(255, (int)(((color >> 8) & 255) * gain));
        int b = min(255, (int)((color & 255) * gain));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void quad(VertexConsumer vc, Matrix4f m, int color, int tile, int lm, int overlay,
                             int a, int b, int c, int d, float nx, float ny, float nz) {
        float ua = u0(tile), va = v0(tile), ub = u1(tile), vb = v1(tile);
        vc.addVertex(m, (a & 1) - 0.5f, ((a >> 1) & 1) - 0.5f, ((a >> 2) & 1) - 0.5f)
          .setColor(color).setUv(ua, vb).setOverlay(overlay).setLight(lm).setNormal(nx, ny, nz);
        vc.addVertex(m, (b & 1) - 0.5f, ((b >> 1) & 1) - 0.5f, ((b >> 2) & 1) - 0.5f)
          .setColor(color).setUv(ua, va).setOverlay(overlay).setLight(lm).setNormal(nx, ny, nz);
        vc.addVertex(m, (c & 1) - 0.5f, ((c >> 1) & 1) - 0.5f, ((c >> 2) & 1) - 0.5f)
          .setColor(color).setUv(ub, va).setOverlay(overlay).setLight(lm).setNormal(nx, ny, nz);
        vc.addVertex(m, (d & 1) - 0.5f, ((d >> 1) & 1) - 0.5f, ((d >> 2) & 1) - 0.5f)
          .setColor(color).setUv(ub, vb).setOverlay(overlay).setLight(lm).setNormal(nx, ny, nz);
    }

    private static void box(VertexConsumer solid, VertexConsumer glow, Matrix4f m, double sx, double sy, double sz,
                            int color, int tile, int light, int overlay, boolean fullbright) {
        var b = new Matrix4f(m).scale((float)sx, (float)sy, (float)sz);
        int lm = fullbright ? LightTexture.FULL_BRIGHT : light;
        boolean emit = fullbright || hasEmissive(tile);
        int[][] faces = {
            {0,2,3,1, 0,0,-1}, {4,5,7,6, 0,0,1},
            {0,4,6,2,-1,0, 0}, {1,3,7,5, 1,0,0},
            {0,1,5,4, 0,-1,0}, {2,6,7,3, 0,1,0}
        };
        for (int[] f : faces) {
            int col = fullbright ? color : shade(color, f[4], f[5], f[6]);
            quad(solid, b, (0xff << 24) | (col & 0xffffff), tile, lm, overlay, f[0], f[1], f[2], f[3], f[4], f[5], f[6]);
            if (emit) {
                quad(glow, b, fullbright ? color : WHITE, tile, LightTexture.FULL_BRIGHT, overlay, f[0], f[1], f[2], f[3], f[4], f[5], f[6]);
            }
        }
    }

    private static Matrix4f at(Matrix4f m, double x, double y, double z) {
        return new Matrix4f(m).translate((float)x, (float)y, (float)z);
    }

    private static void strut(VertexConsumer solid, VertexConsumer glow, Matrix4f m, Vec3 from, Vec3 to,
                              double width, int color, int tile, int light, int overlay, boolean fullbright) {
        Vec3 diff = to.subtract(from);
        float len = (float)diff.length();
        if (len < 0.001f) return;
        var axis = diff.normalize().toVector3f();
        box(solid, glow, at(m, (from.x + to.x) * 0.5, (from.y + to.y) * 0.5, (from.z + to.z) * 0.5)
                .rotate(new Quaternionf().rotationTo(0, 1, 0, axis.x, axis.y, axis.z)),
                width, len, width, color, tile, light, overlay, fullbright);
    }

    private static void ring(VertexConsumer solid, VertexConsumer glow, Matrix4f m, double y, double radius,
                             double w, double h, int segs, int tile, int color, int light, int overlay, boolean fullbright) {
        double step = 2 * PI / segs;
        double span = 2 * radius * tan(step * 0.5) + 0.02;
        var base = at(m, 0, y, 0);
        for (int i = 0; i < segs; i++) {
            var cell = new Matrix4f(base).rotateY((float)(i * step)).translate((float)radius, 0, 0);
            box(solid, glow, cell, w, h, span, color, tile, light, overlay, fullbright);
        }
    }
}
