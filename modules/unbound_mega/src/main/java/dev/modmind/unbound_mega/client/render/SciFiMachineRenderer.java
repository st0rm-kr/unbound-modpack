package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.modmind.unbound_mega.machine.LogisticsMode;
import dev.modmind.unbound_mega.machine.MachineEntity;
import dev.modmind.unbound_mega.orbit.Surface;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static dev.modmind.unbound_mega.client.render.SpaceGeometry.*;
import static java.lang.Math.*;

/**
 * P3: High-detail 1024x1024 PBR-textured & dual-pass emissive 3D renderer for all 15 non-megastructure
 * hard-sci-fi machines, cores, logistics pads, and tactical support pylons in unbound_mega.
 * Faithfully modeled after the 4 approved AI sci-fi concept showcase sheets (Groups A/B/C/D).
 */
public final class SciFiMachineRenderer {
    public static final ResourceLocation LASER_BEAM = ResourceLocation.fromNamespaceAndPath("unbound_mega", "textures/space/laser_beam.png");
    public static final ResourceLocation LASER_CORE = ResourceLocation.fromNamespaceAndPath("unbound_mega", "textures/space/laser_core.png");

    public static RenderType laserBeamLayer() { return RenderType.eyes(LASER_BEAM); }
    public static RenderType laserCoreLayer() { return RenderType.eyes(LASER_CORE); }

    private static final float TILE_STEP = 0.25f;
    private static final float UV_PAD = 0.0025f;
    private static final int WHITE  = 0xffffffff;
    private static final int COOL   = 0xffdce8f4;
    private static final int DARK   = 0xff9fb0c2;
    private static final int CYAN   = 0xff5ef2ff;
    private static final int AZURE  = 0xff3ab8ff;
    private static final int GOLD   = 0xffffc442;
    private static final int IVORY  = 0xfffff6cc;
    private static final int EMERALD= 0xff3effa8;
    private static final int VIOLET = 0xffb862ff;

    private final MultiBufferSource buffers;
    private final VertexConsumer solid;
    private final VertexConsumer glow;
    private final int light;
    private final int overlay;
    private final double time;
    private static final Vector3f SUN = new Vector3f(0.45f, 0.80f, 0.39f).normalize();

    private SciFiMachineRenderer(MultiBufferSource buffers, int light, int overlay, double time, boolean fx) {
        this.buffers = buffers;
        this.solid = buffers.getBuffer(SpaceGeometry.solidLayer());
        this.glow = fx ? buffers.getBuffer(SpaceGeometry.glowLayer()) : null;
        this.light = light;
        this.overlay = overlay;
        this.time = time;
    }

    private static boolean hasEmissive(int tile) {
        return switch (tile) {
            case T_WINDOWS, T_DYSON, T_BRASS, T_RADIATOR, T_OBSIDIAN, T_HAZARD,
                 T_PLASMA, T_GLASS, T_LIGHTSTRIP, T_CABLES -> true;
            default -> false;
        };
    }

    private static float u0(int tile) { return (tile & 3) * TILE_STEP + UV_PAD; }
    private static float v0(int tile) { return (tile >> 2) * TILE_STEP + UV_PAD; }
    private static float u1(int tile) { return ((tile & 3) + 1) * TILE_STEP - UV_PAD; }
    private static float v1(int tile) { return ((tile >> 2) + 1) * TILE_STEP - UV_PAD; }

    private static int shade(int color, float nx, float ny, float nz) {
        float d = nx * SUN.x + ny * SUN.y + nz * SUN.z;
        float gain = 0.54f + 0.46f * max(0f, d) + 0.08f * max(0f, -ny);
        int a = (color >>> 24) & 255;
        int r = min(255, (int)(((color >> 16) & 255) * gain));
        int g = min(255, (int)(((color >> 8) & 255) * gain));
        int b = min(255, (int)((color & 255) * gain));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void quad(VertexConsumer vc, Matrix4f m, int color, int tile, int lm,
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

    private void box(Matrix4f m, double sx, double sy, double sz, int color, int tile, boolean fullbright) {
        var b = new Matrix4f(m).scale((float)sx, (float)sy, (float)sz);
        int lm = fullbright ? LightTexture.FULL_BRIGHT : light;
        boolean emit = glow != null && (fullbright || hasEmissive(tile));
        int[][] faces = {
            {0,2,3,1, 0,0,-1}, {4,5,7,6, 0,0,1},
            {0,4,6,2,-1,0, 0}, {1,3,7,5, 1,0,0},
            {0,1,5,4, 0,-1,0}, {2,6,7,3, 0,1,0}
        };
        for (int[] f : faces) {
            int col = fullbright ? color : shade(color, f[4], f[5], f[6]);
            quad(solid, b, (0xff << 24) | (col & 0xffffff), tile, lm, f[0], f[1], f[2], f[3], f[4], f[5], f[6]);
            if (emit) {
                quad(glow, b, fullbright ? color : WHITE, tile, LightTexture.FULL_BRIGHT, f[0], f[1], f[2], f[3], f[4], f[5], f[6]);
            }
        }
    }

    private static Matrix4f at(Matrix4f m, double x, double y, double z) {
        return new Matrix4f(m).translate((float)x, (float)y, (float)z);
    }

    private static Matrix4f radial(Matrix4f m, double angle, double radius, double y) {
        return new Matrix4f(m).rotateY((float)angle).translate((float)radius, (float)y, 0);
    }

    private void strut(Matrix4f m, Vec3 from, Vec3 to, double width, int color, int tile, boolean fullbright) {
        Vec3 diff = to.subtract(from);
        float len = (float)diff.length();
        if (len < 0.001f) return;
        var axis = diff.normalize().toVector3f();
        box(at(m, (from.x + to.x) * 0.5, (from.y + to.y) * 0.5, (from.z + to.z) * 0.5)
                .rotate(new Quaternionf().rotationTo(0, 1, 0, axis.x, axis.y, axis.z)),
                width, len, width, color, tile, fullbright);
    }

    private void ring(Matrix4f m, double y, double radius, double w, double h, int segs,
                      int tile, int color, boolean fullbright) {
        double step = 2 * PI / segs;
        double span = 2 * radius * tan(step * 0.5) + 0.02;
        var base = at(m, 0, y, 0);
        for (int i = 0; i < segs; i++) {
            box(radial(base, i * step, radius, 0), w, h, span, color, tile, fullbright);
        }
    }

    private void octBase(Matrix4f root, double radius, double height, int tile, int accent, boolean hazardRim) {
        box(at(root, 0, height * 0.5, 0), radius * 1.9, height, radius * 1.9, WHITE, tile, false);
        box(at(root, 0, height * 0.5, 0).rotateY((float)(PI * 0.25)), radius * 1.9, height * 0.96, radius * 1.9, WHITE, tile, false);
        if (hazardRim) {
            ring(root, height * 0.28, radius * 1.02, 0.16, height * 0.45, 8, T_HAZARD, WHITE, false);
        }
        ring(root, height + 0.04, radius * 0.88, 0.10, 0.08, 8, T_LIGHTSTRIP, accent, true);
    }

    private void energyOrb(Matrix4f m, double r, int coreColor, int haloColor) {
        var r1 = new Matrix4f(m).rotateY((float)(time * 0.09)).rotateX((float)(time * 0.06));
        var r2 = new Matrix4f(m).rotateY((float)(-time * 0.07)).rotateZ((float)(time * 0.08));
        box(r1, r, r, r, coreColor, T_PLASMA, true);
        box(r2.rotateX(0.78f).rotateZ(0.78f), r * 1.08, r * 1.08, r * 1.08, haloColor, T_PLASMA, true);
    }

    /**
     * True additive emissive laser beam using 3 crossed double-sided vertical fins (0 / 60 / 120 deg)
     * with LASER_BEAM's smooth Gaussian-to-black radial gradient. Zero hard edges, zero tree darkening,
     * and vivid HDR bloom under Iris / Complementary shaders!
     */
    public static void additiveFinBeam(MultiBufferSource buffers, Matrix4f m, float yStart, float height,
                                       float halfWidthBottom, float halfWidthTop, int rgbColor,
                                       double time, double scrollSpeed, double spinSpeed, float vRepeat) {
        var vc = buffers.getBuffer(laserBeamLayer());
        float v0 = (float)((time * scrollSpeed) % 1.0);
        float v1 = v0 + height * vRepeat;
        int col = 0xff000000 | (rgbColor & 0xffffff);
        for (int p = 0; p < 3; p++) {
            var bm = new Matrix4f(m).translate(0, yStart, 0)
                    .rotateY((float)(time * spinSpeed + p * PI / 3.0));
            // Front & back faces (RenderType.eyes has cull enabled)
            vc.addVertex(bm, -halfWidthBottom, 0, 0).setColor(col).setUv(0f, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
            vc.addVertex(bm, -halfWidthTop, height, 0).setColor(col).setUv(0f, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
            vc.addVertex(bm,  halfWidthTop, height, 0).setColor(col).setUv(1f, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
            vc.addVertex(bm,  halfWidthBottom, 0, 0).setColor(col).setUv(1f, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);

            vc.addVertex(bm,  halfWidthBottom, 0, 0).setColor(col).setUv(1f, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, -1);
            vc.addVertex(bm,  halfWidthTop, height, 0).setColor(col).setUv(1f, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, -1);
            vc.addVertex(bm, -halfWidthTop, height, 0).setColor(col).setUv(0f, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, -1);
            vc.addVertex(bm, -halfWidthBottom, 0, 0).setColor(col).setUv(0f, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, -1);
        }
    }

    /** True additive emissive plasma cylinder / energy ring using LASER_CORE (seamless wrap, Iris bloom-native). */
    public static void additiveCylinder(MultiBufferSource buffers, Matrix4f m, float yStart, float height,
                                        float rBottom, float rTop, int rgbColor,
                                        double time, double scrollSpeed, double spinSpeed, int sides, float vRepeat) {
        var vc = buffers.getBuffer(laserCoreLayer());
        var bm = new Matrix4f(m).translate(0, yStart, 0).rotateY((float)(time * spinSpeed));
        float v0 = (float)((time * scrollSpeed) % 1.0);
        float v1 = v0 + height * vRepeat;
        int col = 0xff000000 | (rgbColor & 0xffffff);
        double step = 2.0 * PI / sides;
        for (int i = 0; i < sides; i++) {
            double a0 = i * step, a1 = (i + 1) * step;
            float c0 = (float)cos(a0), s0 = (float)sin(a0);
            float c1 = (float)cos(a1), s1 = (float)sin(a1);
            float uA = (float)i / sides, uB = (float)(i + 1) / sides;
            vc.addVertex(bm, c0 * rBottom, 0, s0 * rBottom).setColor(col).setUv(uA, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(c0, 0, s0);
            vc.addVertex(bm, c0 * rTop, height, s0 * rTop).setColor(col).setUv(uA, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(c0, 0, s0);
            vc.addVertex(bm, c1 * rTop, height, s1 * rTop).setColor(col).setUv(uB, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(c1, 0, s1);
            vc.addVertex(bm, c1 * rBottom, 0, s1 * rBottom).setColor(col).setUv(uB, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(c1, 0, s1);
            // Inner face for hollow rings viewed from below/above
            vc.addVertex(bm, c1 * rBottom, 0, s1 * rBottom).setColor(col).setUv(uB, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(-c1, 0, -s1);
            vc.addVertex(bm, c1 * rTop, height, s1 * rTop).setColor(col).setUv(uB, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(-c1, 0, -s1);
            vc.addVertex(bm, c0 * rTop, height, s0 * rTop).setColor(col).setUv(uA, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(-c0, 0, -s0);
            vc.addVertex(bm, c0 * rBottom, 0, s0 * rBottom).setColor(col).setUv(uA, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(-c0, 0, -s0);
        }
    }

    /** Additive glowing helical energy arc ribbon corkscrewing along a laser beam. */
    private void additiveHelix(Matrix4f m, float yStart, float height, float radius, float ribbonW,
                               double turns, double spinOffset, int rgbColor) {
        var vc = buffers.getBuffer(laserBeamLayer());
        int segs = 48;
        int col = 0xff000000 | (rgbColor & 0xffffff);
        float vScroll = (float)((time * 0.25) % 1.0);
        for (int i = 0; i < segs; i++) {
            float f0 = i / (float)segs, f1 = (i + 1) / (float)segs;
            float y0 = yStart + f0 * height, y1 = yStart + f1 * height;
            double a0 = f0 * turns * 2.0 * PI + spinOffset;
            double a1 = f1 * turns * 2.0 * PI + spinOffset;
            float r0 = radius * (0.85f + 0.15f * (float)sin(f0 * PI * 4.0 + time * 0.18));
            float r1 = radius * (0.85f + 0.15f * (float)sin(f1 * PI * 4.0 + time * 0.18));
            float c0 = (float)cos(a0), s0 = (float)sin(a0);
            float c1 = (float)cos(a1), s1 = (float)sin(a1);
            float vA = vScroll + f0 * 6f, vB = vScroll + f1 * 6f;
            // Radial ribbon quad (front + back)
            vc.addVertex(m, c0 * (r0 - ribbonW), y0, s0 * (r0 - ribbonW)).setColor(col).setUv(0f, vA).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            vc.addVertex(m, c1 * (r1 - ribbonW), y1, s1 * (r1 - ribbonW)).setColor(col).setUv(0f, vB).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            vc.addVertex(m, c1 * (r1 + ribbonW), y1, s1 * (r1 + ribbonW)).setColor(col).setUv(1f, vB).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            vc.addVertex(m, c0 * (r0 + ribbonW), y0, s0 * (r0 + ribbonW)).setColor(col).setUv(1f, vA).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);

            vc.addVertex(m, c0 * (r0 + ribbonW), y0, s0 * (r0 + ribbonW)).setColor(col).setUv(1f, vA).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, -1, 0);
            vc.addVertex(m, c1 * (r1 + ribbonW), y1, s1 * (r1 + ribbonW)).setColor(col).setUv(1f, vB).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, -1, 0);
            vc.addVertex(m, c1 * (r1 - ribbonW), y1, s1 * (r1 - ribbonW)).setColor(col).setUv(0f, vB).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, -1, 0);
            vc.addVertex(m, c0 * (r0 - ribbonW), y0, s0 * (r0 - ribbonW)).setColor(col).setUv(0f, vA).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, -1, 0);
        }
    }

    /** Additive luminous starburst impact flare (3 crossed soft radial fins, zero dark artifacts). */
    private void additiveFlare(Matrix4f m, float y, float radius, int rgbColor) {
        for (int axis = 0; axis < 3; axis++) {
            var fm = new Matrix4f(m).translate(0, y, 0)
                    .rotateY((float)(time * 0.05 + axis * PI / 3.0))
                    .rotateX(axis == 2 ? (float)(PI * 0.5) : 0f);
            additiveFinBeam(buffers, fm, -radius, radius * 2f, radius, radius, rgbColor, time, 0.0, 0.0, 0.5f / radius);
        }
    }

    // =========================================================================
    // GROUP A1: DYSON HIGH-ENERGY BEAM RECEIVER TOWER (Concept A Left)
    // =========================================================================
    public static void rayReceiver(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                                   double ticks, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        boolean active = m.active();

        // Heavy octagonal base plinth + glowing amber power conduit spine (y = 0..2.7)
        r.octBase(root, 1.48, 0.55, T_HULL, GOLD, true);
        r.box(at(root, 0, 1.55, 0), 1.18, 2.15, 1.18, WHITE, T_ARMOR, false);
        for (int i = 0; i < 4; i++) {
            var butt = radial(root, i * PI / 2.0 + PI / 4.0, 0.78, 1.45);
            r.box(butt, 0.36, 1.85, 0.42, WHITE, T_HULL, false);
            r.box(at(butt, 0.18, 0, 0), 0.08, 1.55, 0.14, active ? GOLD : DARK, T_LIGHTSTRIP, active);
        }
        r.ring(root, 2.65, 0.92, 0.32, 0.28, 12, T_BRASS, WHITE, false);

        // 8 Unfolding Sunflower-style Black-Gold Photovoltaic Collector Petals!
        var dish = new Matrix4f(root).translate(0, 3.05f, 0).rotateY((float)(ticks * (active ? 0.015 : 0.004)));
        for (int i = 0; i < 8; i++) {
            double a = i * PI / 4.0;
            var pm = new Matrix4f(dish).rotateY((float)a).translate(0.75f, 0.12f, 0).rotateZ(0.62f);
            r.box(at(pm, 0.65, 0, 0), 1.45, 0.12, 0.88, WHITE, T_DYSON, false);
            r.box(at(pm, 0.65, -0.09, 0), 1.50, 0.08, 0.94, DARK, T_HULL, false);
            r.box(at(pm, 1.38, 0.02, 0), 0.10, 0.14, 0.84, active ? GOLD : COOL, T_LIGHTSTRIP, active);
        }

        // 4 Curved Upper Containment Arch Struts holding the Floating Golden Beam Intake Halo!
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2.0;
            double ca = cos(a), sa = sin(a);
            r.strut(dish, new Vec3(ca * 0.85, 0.15, sa * 0.85), new Vec3(ca * 0.65, 1.65, sa * 0.65), 0.12, COOL, T_SILVER, false);
        }
        r.ring(at(dish, 0, 1.72 + 0.06 * sin(ticks * 0.08), 0), 0, 0.72, 0.12, 0.10, 16, T_LIGHTSTRIP, active ? GOLD : COOL, true);
        // Spinning central plasma focus crystal sphere (electric cyan-white core when beaming!)
        r.energyOrb(at(dish, 0, 0.65 + 0.05 * sin(ticks * 0.1), 0), active ? 0.46 : 0.36, active ? 0xffe4ffff : AZURE, active ? CYAN : AZURE);
        if (fx && active) {
            // High-Energy Additive Cyan-Blue Dyson Orbital Laser Beam (Iris/Complementary HDR bloom native!)
            float baseY = 3.70f;
            float beamH = 140.0f;
            float pulse = 1.0f + 0.05f * (float)sin(ticks * 0.24);
            // Layer 1: Blazing incandescent white-cyan inner laser cylinder
            additiveCylinder(buffers, root, baseY, beamH, 0.13f * pulse, 0.16f * pulse, 0xb8f6ff, ticks, 0.26, 0.07, 14, 0.22f);
            // Layer 2: Crisp glowing cyan-white core fins (zero hard borders!)
            additiveFinBeam(buffers, root, baseY, beamH, 0.28f * pulse, 0.34f * pulse, 0xd4ffff, ticks, 0.22, 0.03, 0.16f);
            // Layer 3: Saturated electric laser cyan-blue main beam sheath
            additiveFinBeam(buffers, root, baseY, beamH, 0.62f * pulse, 0.78f * pulse, 0x1cb8ff, ticks, 0.13, -0.02, 0.11f);
            // Layer 4: Wide soft deep-azure atmospheric ionization glow (pure additive bloom, zero tree darkening!)
            additiveFinBeam(buffers, root, baseY, beamH, 1.15f, 1.40f, 0x093a78, ticks, 0.07, 0.01, 0.07f);
            // Layer 5: Twin counter-spiraling electric-blue helical arc filaments corkscrewing down the laser!
            r.additiveHelix(root, baseY + 0.2f, 56.0f, 0.48f * pulse, 0.11f, 5.0, ticks * 0.12, 0x38d8ff);
            r.additiveHelix(root, baseY + 0.2f, 56.0f, 0.42f * pulse, 0.09f, 5.0, ticks * 0.12 + PI, 0x1678ff);
            // Layer 6: Descending laser compression wavefront rings streaming down into the golden intake halo!
            for (int k = 0; k < 8; k++) {
                double frac = 1.0 - ((ticks * 0.026 + k / 8.0) % 1.0);
                float ry = baseY + 0.25f + (float)(frac * frac * 48.0);
                float rr = 0.22f + (float)(frac * 0.42);
                double env = sin(frac * PI);
                int cr = (int)(0x30 * env), cg = (int)(0xd8 * env), cb = (int)(0xff * env);
                int ringCol = (cr << 16) | (cg << 8) | cb;
                additiveCylinder(buffers, root, ry, 0.26f, rr, rr * 1.08f, ringCol, ticks, 0.18, k % 2 == 0 ? 0.08 : -0.08, 16, 1.2f);
            }
            // Layer 7: Radiant cyan-white focal impact flare at the focus crystal!
            r.additiveFlare(root, baseY + 0.05f, 0.85f * pulse, 0x2ec8ff);
            r.additiveFlare(root, baseY + 0.05f, 0.44f * pulse, 0xb8ffff);

            // Layer 8: Sleek 48-block wireless laser power tethers + traveling energy pulse beads!
            if (m.wirelessBeamsVisible() && !m.wirelessLinks().isEmpty()) {
                var origin = m.getBlockPos();
                var start = new Vec3(0.0, 3.70, 0.0);
                for (var target : m.wirelessLinks()) {
                    var end = new Vec3(
                            target.getX() - origin.getX(),
                            target.getY() - origin.getY() + 0.92,
                            target.getZ() - origin.getZ());
                    var delta = end.subtract(start);
                    double len = delta.length();
                    if (len < 0.4 || len > 52.0) continue;
                    var dir = delta.scale(1.0 / len);
                    var align = new Matrix4f(root)
                            .translate((float)start.x, (float)start.y, (float)start.z)
                            .rotate(new Quaternionf().rotationTo(0f, 1f, 0f, (float)dir.x, (float)dir.y, (float)dir.z));
                    // Delicate electric-cyan inner filament + soft gold-cyan outer sheath
                    additiveCylinder(buffers, align, 0f, (float)len, 0.024f, 0.020f, 0xb8f8ff, ticks, 0.35, 0.14, 6, (float)(len * 0.25));
                    additiveFinBeam(buffers, align, 0f, (float)len, 0.068f, 0.055f, 0x22c8ff, ticks, 0.28, 0.04, (float)(len * 0.18));
                    // Two traveling energy pulse beads streaming from the Ray Receiver into the machine!
                    double seed = ((target.getX() * 31 + target.getZ() * 17) & 255) / 255.0;
                    for (int p = 0; p < 2; p++) {
                        double frac = ((ticks * 0.032 + seed + p * 0.5) % 1.0);
                        float py = (float)(frac * len);
                        additiveCylinder(buffers, align, py - 0.18f, 0.36f, 0.085f, 0.085f, 0xffe488, ticks, 0.4, 0.2, 8, 1.0f);
                    }
                    // Compact cyan reception spark flare at the target machine
                    r.additiveFlare(new Matrix4f(root).translate((float)end.x, (float)end.y, (float)end.z), 0f, 0.26f, 0x4ae4ff);
                }
            }
        }
    }

    // =========================================================================
    // GROUP A2: ORBITAL MASS LAUNCHER RAILGUN (Concept A Center)
    // =========================================================================
    public static void massLauncher(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                                    double ticks, float age, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        boolean firing = age >= 0 && age < 10;

        // Heavy octagonal hazard-rimmed rotating turntable base
        r.octBase(root, 1.55, 0.58, T_HULL, GOLD, true);
        if (fx) {
            // Counter-rotating cyan telemetry azimuth ring on the base turntable
            var az = new Matrix4f(root).translate(0, 0.62f, 0).rotateY((float)(-ticks * 0.035));
            r.ring(az, 0, 1.32, 0.06, 0.06, 16, T_LIGHTSTRIP, firing ? IVORY : CYAN, true);
        }
        double phase = m.phase(ticks);
        double tiltRad = m.tilt(phase);
        var turret = new Matrix4f(root).rotateY((float)(PI / 2.0 - phase));
        r.ring(turret, 0.66, 1.15, 0.35, 0.24, 16, T_ARMOR, WHITE, false);

        // Animated recoil & barrel elevation
        float kick = !firing ? 0f : (float)(age * exp(-age * 0.65) * 0.62);
        var gun = new Matrix4f(turret).translate(0, 1.85f, 0).rotateX((float)tiltRad).translate(0, -kick, 0);

        // Twin heavy hydraulic trunnion arms + articulated dynamic recoil pistons tracking barrel tilt & kick!
        double sinT = sin(tiltRad), cosT = cos(tiltRad);
        double anchorY = 1.85 + 0.72 * cosT - kick * cosT;
        double anchorZ = 0.72 * sinT - kick * sinT;
        for (int s = -1; s <= 1; s += 2) {
            r.box(at(turret, s * 0.86, 1.35, -0.15), 0.36, 1.35, 0.95, WHITE, T_ARMOR, false);
            r.strut(turret, new Vec3(s * 0.85, 0.75, 0.85), new Vec3(s * 0.72, anchorY, anchorZ), 0.16, COOL, T_SILVER, false);
            r.box(at(turret, s * 0.88, 1.85, 0), 0.42, 0.42, 0.42, WHITE, T_BRASS, false);
        }
        // Rotating orbital trajectory radar dish mounted on starboard trunnion!
        var radar = new Matrix4f(turret).translate(1.18f, 1.82f, -0.25f).rotateY((float)(ticks * 0.09));
        r.box(radar, 0.12, 0.46, 0.12, COOL, T_SILVER, false);
        r.box(at(radar, 0, 0.28, 0.12).rotateX(0.45f), 0.52, 0.34, 0.08, WHITE, T_HULL, false);
        if (fx) r.box(at(radar, 0, 0.28, 0.18).rotateX(0.45f), 0.12, 0.12, 0.12, CYAN, T_LIGHTSTRIP, true);

        // Rear heavy breech block + continuously spinning electromagnetic induction turbine collar!
        r.box(at(gun, 0, -0.55, 0), 1.32, 1.55, 1.32, WHITE, T_HULL, false);
        r.box(at(gun, 0, -0.55, 0), 1.38, 0.22, 1.38, GOLD, T_HAZARD, false);
        var breechSpin = new Matrix4f(gun).translate(0, -0.15f, 0).rotateY((float)(ticks * (m.active() || firing ? 0.22 : 0.06)));
        r.ring(breechSpin, 0, 0.86, 0.14, 0.20, 12, T_BRASS, WHITE, false);
        if (fx) r.ring(breechSpin, 0, 0.90, 0.06, 0.08, 12, T_LIGHTSTRIP, firing ? IVORY : GOLD, true);

        // 4 Sleek long electromagnetic accelerator rails soaring 4.4 blocks along the barrel!
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                r.box(at(gun, sx * 0.44, 2.15, sz * 0.44), 0.24, 4.45, 0.24, WHITE, T_ARMOR, false);
                r.box(at(gun, sx * 0.34, 2.25, sz * 0.34), 0.08, 4.15, 0.08, firing ? IVORY : CYAN, T_LIGHTSTRIP, true);
            }
        }
        // 5 Glowing Cyan Electromagnetic Capacitor Acceleration Rings with cascading sequential charge wave!
        double wavePos = (ticks * (m.active() || firing ? 0.34 : 0.14)) % 5.0;
        for (int k = 0; k < 5; k++) {
            double cy = 0.65 + k * 0.82;
            double dist = Math.min(Math.abs(wavePos - k), 5.0 - Math.abs(wavePos - k));
            boolean pulse = fx && (firing || dist < 0.72);
            double ringR = pulse ? 0.40 : 0.36;
            r.ring(gun, cy, 0.58, 0.14, 0.16, 12, T_HULL, WHITE, false);
            r.ring(gun, cy, ringR, 0.09, 0.14, 12, T_PLASMA, pulse ? IVORY : CYAN, true);
        }
        // Central additive glowing plasma rail bore (Iris bloom-native!)
        if (fx) {
            float coreR = firing ? 0.16f : 0.09f;
            float haloR = firing ? 0.42f : 0.24f;
            additiveCylinder(buffers, gun, 0.25f, 4.25f, coreR, coreR * 0.85f, firing ? 0xffe8a8 : 0x5ef2ff, ticks, -0.26, 0.12, 10, 0.35f);
            additiveFinBeam(buffers, gun, 0.25f, 4.25f, haloR, haloR * 0.82f, firing ? 0x6698ff : 0x1878cc, ticks, -0.18, 0.05, 0.25f);
        }
    }

    // =========================================================================
    // GROUP A3: ORBITAL GRAVITY STRESS TURBINE (Concept A Right)
    // =========================================================================
    public static void stressTurbine(PoseStack pose, MultiBufferSource buffers, double ticks, float speedRpm,
                                     int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        boolean running = abs(speedRpm) > 0.1f;
        double spin = ticks * (running ? max(0.08, abs(speedRpm) * 0.0022) : 0.012);

        // Compact 1-block-wide gearbox base leaving adjacent (+-1, 0, 0) blocks 100% open for Create Shafts!
        r.box(at(root, 0, 0.22, 0), 0.94, 0.44, 1.38, WHITE, T_HULL, false);
        r.box(at(root, 0, 0.50, 0), 0.88, 0.56, 0.92, WHITE, T_ARMOR, false);

        // Standard Create-aligned Horizontal Output Drive Shaft at y = 0.50 with glowing coupling sockets on +-X faces!
        var lowShaft = new Matrix4f(root).translate(0, 0.50f, 0).rotateX((float)spin);
        r.box(lowShaft, 1.06, 0.26, 0.26, COOL, T_SILVER, false);
        r.box(new Matrix4f(lowShaft).rotateX((float)(PI * 0.25)), 1.04, 0.24, 0.24, WHITE, T_BRASS, false);
        for (int s = -1; s <= 1; s += 2) {
            var flange = new Matrix4f(root).translate(s * 0.47f, 0.50f, 0).rotateZ((float)(PI / 2.0));
            r.ring(flange, 0, 0.28, 0.08, 0.08, 12, T_BRASS, WHITE, false);
            if (fx) r.ring(flange, 0, 0.31, 0.04, 0.05, 12, T_LIGHTSTRIP, running ? CYAN : AZURE, true);
        }

        // Angled Twin Cantilever Stanchion Arms rising ABOVE y = 1.05 so adjacent shaft blocks stay completely clear!
        for (int s = -1; s <= 1; s += 2) {
            r.strut(root, new Vec3(s * 0.36, 0.72, 0.26), new Vec3(s * 0.88, 2.08, 0.16), 0.24, WHITE, T_ARMOR, false);
            r.strut(root, new Vec3(s * 0.36, 0.72, -0.26), new Vec3(s * 0.88, 2.08, -0.16), 0.24, WHITE, T_ARMOR, false);
            r.box(at(root, s * 0.88, 2.08, 0), 0.34, 0.56, 0.62, WHITE, T_HULL, false);
            // Glowing Blue Magnetic Flux Coils wrapping each upper bearing housing!
            var bearing = new Matrix4f(root).translate(s * 0.72f, 2.08f, 0).rotateZ((float)(PI / 2.0));
            r.ring(bearing, 0, 0.44, 0.16, 0.32, 12, T_BRASS, WHITE, false);
            r.ring(bearing, s * -0.13, 0.50, 0.10, 0.12, 12, T_LIGHTSTRIP, running ? CYAN : AZURE, true);
        }
        // Upper Central Horizontal Flywheel Axle Shaft + Vertical Torque Transfer Column
        r.box(at(root, 0, 2.08, 0), 1.88, 0.28, 0.28, COOL, T_SILVER, false);
        r.box(at(root, 0, 1.28, 0), 0.24, 1.35, 0.24, WHITE, T_BRASS, false);

        // Twin Parallel Counter-Rotating Heavy Gyroscopic Gravity Flywheel Rotors (at y = 2.08)!
        for (int idx = -1; idx <= 1; idx += 2) {
            var wheel = new Matrix4f(root).translate(idx * 0.34f, 2.08f, 0)
                    .rotateX((float)(spin * idx))
                    .rotateZ((float)(PI / 2.0));
            r.ring(wheel, 0, 1.15, 0.22, 0.24, 16, T_ARMOR, WHITE, false);
            r.ring(wheel, 0, 0.94, 0.14, 0.20, 16, T_BRASS, WHITE, false);
            if (fx && running) {
                r.ring(wheel, 0, 1.05, 0.06, 0.08, 16, T_LIGHTSTRIP, CYAN, true);
            }
            for (int spoke = 0; spoke < 6; spoke++) {
                var sm = new Matrix4f(wheel).rotateY((float)(spoke * PI / 3.0));
                r.box(at(sm, 0.50, 0, 0), 0.92, 0.15, 0.14, COOL, T_TRUSS, false);
            }
        }
    }

    // =========================================================================
    // GROUP B2: HOLOGRAPHIC STAR-MAP COMMAND HOLOTABLE (Concept B Right)
    // =========================================================================
    public static void commandHolotable(PoseStack pose, MultiBufferSource buffers, double ticks,
                                        int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // Monumental Octagonal Slanted Tactical Bridge Console (3.0 blocks wide!)
        r.octBase(root, 1.42, 0.72, T_ARMOR, GOLD, false);
        r.ring(root, 0.84, 1.28, 0.42, 0.26, 8, T_HULL, WHITE, false);
        // 8 Slanted glowing tactical keyboard / telemetry control consoles around the rim
        for (int i = 0; i < 8; i++) {
            double a = i * PI / 4.0;
            var kb = new Matrix4f(root).rotateY((float)a).translate(1.24f, 0.96f, 0).rotateZ(-0.38f);
            r.box(kb, 0.38, 0.08, 0.72, WHITE, T_WINDOWS, false);
            if (fx) r.box(at(kb, 0, 0.05, 0), 0.28, 0.03, 0.58, i % 2 == 0 ? CYAN : GOLD, T_LIGHTSTRIP, true);
        }
        // Central sunken glass star-projection dish
        r.ring(root, 0.96, 0.88, 0.14, 0.12, 16, T_SILVER, COOL, false);
        r.box(at(root, 0, 0.88, 0), 1.55, 0.08, 1.55, WHITE, T_GLASS, false);

        // Luminous 3D Rotating Holographic Solar System with Dyson Shell & Orbiting Planets!
        if (fx) {
            var holo = at(root, 0, 1.95, 0);
            // Additive holographic cyan emitter projection cone
            additiveFinBeam(buffers, root, 0.92f, 1.02f, 0.14f, 0.72f, 0x1468aa, ticks, -0.06, 0.03, 0.45f);
            additiveCylinder(buffers, root, 0.92f, 1.02f, 0.08f, 0.24f, 0x2694cc, ticks, -0.08, 0.05, 12, 0.5f);
            // Radiant Holographic Golden Sun + Spinning Dyson Gimbal Rings!
            r.energyOrb(holo, 0.36, IVORY, GOLD);
            r.ring(new Matrix4f(holo).rotateY((float)(ticks * 0.03)).rotateX(0.45f), 0, 0.58, 0.04, 0.04, 24, T_LIGHTSTRIP, GOLD, true);
            r.ring(new Matrix4f(holo).rotateY((float)(-ticks * 0.025)).rotateZ(0.65f), 0, 0.64, 0.03, 0.03, 24, T_LIGHTSTRIP, CYAN, true);
            // 3 Concentric Planetary Orbits + Orbiting Glowing Planets & Megastructures
            double[] radii = {0.92, 1.28, 1.62};
            double[] speeds = {0.034, -0.021, 0.015};
            int[] colors = {AZURE, GOLD, CYAN};
            for (int p = 0; p < 3; p++) {
                var orbit = new Matrix4f(holo).rotateX((float)(0.16 * (p - 1)));
                r.ring(orbit, 0, radii[p], 0.025, 0.025, 32, T_LIGHTSTRIP, 0x995ef2ff, true);
                double ang = ticks * speeds[p] + p * 2.1;
                var pm = new Matrix4f(orbit).translate((float)(cos(ang) * radii[p]), 0, (float)(sin(ang) * radii[p]));
                r.energyOrb(pm, 0.11 + p * 0.02, colors[p], WHITE);
                // Tiny orbital megastructure marker ring around each planet
                r.ring(new Matrix4f(pm).rotateX(0.5f).rotateY((float)(ticks * 0.08)), 0, 0.19, 0.02, 0.02, 12, T_LIGHTSTRIP, GOLD, true);
            }
        }
    }

    // =========================================================================
    // GROUP C1A: ORBITAL HARVESTER CORE (Concept C Bottom-Left Left)
    // =========================================================================
    public static void harvesterCore(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                                     double ticks, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        boolean active = m.active();

        // Heavy Industrial Floor Mounting Deck + 4 Angled Shock Struts
        r.box(at(root, 0, 0.22, 0), 2.55, 0.44, 2.35, WHITE, T_HULL, false);
        r.box(at(root, 0, 0.25, 0), 2.65, 0.18, 2.45, WHITE, T_HAZARD, false);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                r.strut(root, new Vec3(sx * 1.1, 0.35, sz * 0.95), new Vec3(sx * 0.85, 1.35, sz * 0.72), 0.24, WHITE, T_ARMOR, false);
            }
        }
        // Horizontal Heavy Armored Centrifuge Reactor Drum with Glowing Cyan Plasma Veins!
        double spin = ticks * (active ? 0.09 : 0.015);
        var drum = new Matrix4f(root).translate(0, 1.48f, 0).rotateZ((float)(PI / 2.0));
        r.box(drum, 1.45, 2.1, 1.45, WHITE, T_HULL, false);
        for (int k = -2; k <= 2; k++) {
            double off = k * 0.44;
            var rm = new Matrix4f(drum).translate(0, (float)off, 0).rotateY((float)(spin * (k % 2 == 0 ? 1 : -1)));
            r.ring(rm, 0, 0.96, 0.22, 0.22, 16, T_ARMOR, WHITE, false);
            if (fx) r.ring(rm, 0, 0.98, 0.07, 0.10, 16, T_LIGHTSTRIP, active ? CYAN : AZURE, true);
        }
        // Spinning front & rear turbine core faces
        for (int s = -1; s <= 1; s += 2) {
            r.energyOrb(at(root, s * 1.15, 1.48, 0), active ? 0.45 : 0.32, CYAN, IVORY);
        }
    }

    // =========================================================================
    // GROUP C1B: STELLAR FORGE CORE (Concept C Bottom-Left Right)
    // =========================================================================
    public static void stellarForgeCore(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                                        double ticks, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        boolean active = m.active();
        float prog = m.forgeRatio();
        float age = (float)(ticks - m.lastPulseTick());
        boolean bursting = age >= 0f && age < 72f;

        // Stepped Black-and-Gold Octagonal Crucible Pedestal
        r.octBase(root, 1.55, 0.56, T_HULL, GOLD, false);
        r.ring(root, 0.68, 1.18, 0.28, 0.24, 16, T_BRASS, WHITE, false);
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2.0 + PI / 4.0;
            r.strut(root, new Vec3(cos(a) * 1.25, 0.55, sin(a) * 1.25), new Vec3(cos(a) * 0.95, 1.95, sin(a) * 0.95),
                    0.22, WHITE, T_BRASS, false);
        }

        // Triple Nested Counter-Rotating Black-Gold Gyroscopic Magnetic Containment Rings!
        // Accelerate dramatically into Nidavellir Star-Forge overdrive as forging progresses or bursts!
        var center = at(root, 0, 2.25, 0);
        double speed = bursting ? 0.42 : (active ? 0.085 + 0.36 * prog * prog : 0.022);
        var g1 = new Matrix4f(center).rotateY((float)(ticks * speed)).rotateX(0.45f);
        var g2 = new Matrix4f(center).rotateY((float)(-ticks * speed * 1.38)).rotateZ(0.85f);
        var g3 = new Matrix4f(center).rotateX((float)(ticks * speed * 1.75)).rotateY(0.35f);
        r.ring(g1, 0, 1.48, 0.18, 0.22, 24, T_BRASS, WHITE, false);
        r.ring(g1, 0, 1.52, 0.06, 0.08, 24, T_LIGHTSTRIP, (active || bursting) ? IVORY : GOLD, true);
        r.ring(g2, 0, 1.18, 0.15, 0.18, 20, T_HULL, WHITE, false);
        r.ring(g2, 0, 1.21, 0.05, 0.07, 20, T_LIGHTSTRIP, active ? IVORY : GOLD, true);
        r.ring(g3, 0, 0.88, 0.12, 0.14, 18, T_BRASS, WHITE, false);

        // Levitating Miniature Stellar Singularity Core!
        double pulse = active ? (0.14 + 0.18 * prog) * sin(ticks * (0.28 + 0.35 * prog)) : 0.04 * sin(ticks * 0.08);
        double orbSize = bursting && age < 12f ? (0.95 - age * 0.065) : (0.58 + prog * 0.26 + pulse);
        r.energyOrb(center, Math.max(0.18, orbSize), IVORY, (active && prog > 0.65f) || bursting ? 0xffffffe8 : GOLD);

        // === THOR / NIDAVELLIR STAR-FORGE HDR ADDITIVE CINEMATIC ===
        if (fx && active) {
            float intensity = 0.55f + 0.95f * prog;
            // Blazing molten stellar corona beam pouring from the star straight through the forge anvil!
            additiveCylinder(buffers, root, -60f, 150f, 0.22f * intensity, 0.28f * intensity, 0xfff6d2, ticks, 0.32, 0.10, 14, 0.20f);
            additiveFinBeam(buffers, root, -60f, 150f, 0.58f * intensity, 0.72f * intensity, 0xffaa22, ticks, 0.24, 0.04, 0.14f);
            additiveFinBeam(buffers, root, -60f, 150f, 1.18f * intensity, 1.45f * intensity, 0xb83608, ticks, 0.14, -0.02, 0.08f);
            // Twin counter-spiraling solar plasma helices funneling stellar fire into the crucible!
            r.additiveHelix(root, 2.25f, 38.0f, 1.35f - 0.55f * prog, 0.14f * intensity, 6.0, ticks * (0.16 + 0.24 * prog), 0xffc838);
            r.additiveHelix(root, 2.25f, 38.0f, 1.15f - 0.45f * prog, 0.11f * intensity, 6.0, ticks * (0.16 + 0.24 * prog) + PI, 0xffeeb0);
            // 6 Converging Star-Energy Arcs locking onto the molten core at high charge (>55%)!
            if (prog > 0.45f) {
                float arcFade = Math.min(1f, (prog - 0.45f) / 0.35f);
                int cCol = ((int)(0xff * arcFade) << 16) | ((int)(0xd0 * arcFade) << 8) | (int)(0x60 * arcFade);
                for (int k = 0; k < 6; k++) {
                    double a = k * PI / 3.0 + ticks * 0.07;
                    var from = new Vec3(cos(a) * 3.8, 5.2 + 0.8 * sin(ticks * 0.15 + k), sin(a) * 3.8);
                    var to = new Vec3(0, 2.25, 0);
                    var d = to.subtract(from);
                    double len = d.length();
                    var align = new Matrix4f(root).translate((float)from.x, (float)from.y, (float)from.z)
                            .rotate(new Quaternionf().rotationTo(0f, 1f, 0f, (float)(d.x / len), (float)(d.y / len), (float)(d.z / len)));
                    additiveCylinder(buffers, align, 0f, (float)len, 0.045f, 0.095f, cCol, ticks, 0.45, 0.2, 6, 1.2f);
                }
            }
            r.additiveFlare(root, 2.25f, 1.45f * intensity, 0xffaa28);
            r.additiveFlare(root, 2.25f, 0.78f * intensity, 0xfff8d8);
        }

        if (fx && bursting) {
            if (age < 12f) {
                // Phase A (0..12t): Violent Singularity Collapse & Star-Hammer Drop!
                float f = age / 12f;
                float collapseR = 5.5f * (1f - f) + 0.35f;
                additiveCylinder(buffers, root, 2.15f, 0.22f, collapseR, collapseR * 1.04f, 0xffe480, ticks, 0.4, 0.25, 28, 1.0f);
                additiveFinBeam(buffers, root, 2.25f, 140f, 0.35f + 1.8f * f, 0.55f + 2.4f * f, 0xfff4c8, ticks, 0.5, 0.12, 0.15f);
                r.additiveFlare(root, 2.25f, 1.2f + 2.4f * f, 0xfff8dc);
            } else {
                // Phase B & C (12..72t): SUPERNOVA STAR-HAMMER IMPACT!
                float e = (age - 12f) / 60f;
                float env = (float)Math.pow(1.0 - e, 1.8);
                int goldCol = ((int)(0xff * env) << 16) | ((int)(0xbe * env) << 8) | (int)(0x2e * env);
                int whiteCol = ((int)(0xff * env) << 16) | ((int)(0xf6 * env) << 8) | (int)(0xd4 * env);
                int cyanCol = ((int)(0x55 * env) << 16) | ((int)(0xe8 * env) << 8) | (int)(0xff * env);
                // Titanic vertical supernova star pillar
                additiveCylinder(buffers, root, -40f, 180f, 1.45f * env + 0.15f, 1.85f * env + 0.2f, whiteCol, ticks, 0.45, 0.14, 16, 0.18f);
                additiveFinBeam(buffers, root, -40f, 180f, 3.2f * env + 0.3f, 4.0f * env + 0.4f, goldCol, ticks, 0.30, -0.05, 0.10f);
                // Triple Expanding Golden-White Supernova Shockwave Rings racing 22 blocks across the cathedral!
                float r1 = 1.2f + e * 22.0f;
                float r2 = 0.8f + Math.max(0f, e - 0.10f) * 18.0f;
                float r3 = 0.6f + Math.max(0f, e - 0.20f) * 14.0f;
                additiveCylinder(buffers, root, 1.95f, 0.55f * env + 0.08f, r1, r1 * 1.04f, goldCol, ticks, 0.35, 0.06, 36, 1.5f);
                additiveCylinder(buffers, root, 2.35f, 0.35f * env + 0.05f, r2, r2 * 1.03f, whiteCol, ticks, 0.35, -0.08, 32, 1.5f);
                additiveCylinder(buffers, root, 2.85f, 0.28f * env + 0.04f, r3, r3 * 1.03f, cyanCol, ticks, 0.30, 0.10, 28, 1.2f);
                // Blazing Impact Star Flare
                r.additiveFlare(root, 2.25f, 4.8f * env + 0.4f, goldCol);
                r.additiveFlare(root, 2.25f, 2.8f * env + 0.2f, whiteCol);
            }
        }
    }

    // =========================================================================
    // GROUP C2: ORBITAL DROP SENDER & LANDING PAD (Concept C Top-Left)
    // =========================================================================
    public static void dropPad(PoseStack pose, MultiBufferSource buffers, boolean sender,
                               double ticks, float age, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // Wide Octagonal Starport Pad with Hazard Chevron Perimeter & Glowing Beacons (3.2x3.2!)
        r.octBase(root, 1.62, 0.34, T_ARMOR, sender ? GOLD : CYAN, true);
        r.ring(root, 0.36, 1.18, 0.12, 0.08, 16, T_HULL, WHITE, false);
        // 4 Retractable Corner Magnetic Docking Clamps + Strobe Beacons
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2.0 + PI / 4.0;
            var clamp = radial(root, a, 1.45, 0.55);
            r.box(clamp, 0.42, 0.52, 0.48, WHITE, T_HULL, false);
            r.box(at(clamp, -0.18, 0.28, 0), 0.24, 0.16, 0.34, COOL, T_SILVER, false);
            if (fx) {
                boolean blink = sin(ticks * 0.24 + i * 1.5) > 0;
                r.box(at(clamp, 0, 0.38, 0), 0.16, 0.14, 0.16, blink ? (sender ? GOLD : CYAN) : DARK, T_LIGHTSTRIP, blink);
            }
        }
        if (sender) {
            // Sleek Vertical Drop-Pod Silo Gantry + Angled Blast Deflector Wings
            for (int s = -1; s <= 1; s += 2) {
                var def = new Matrix4f(root).translate(s * 0.95f, 0.95f, 0).rotateZ((float)(s * -0.45));
                r.box(def, 0.16, 1.15, 0.88, WHITE, T_ARMOR, false);
                r.box(at(root, s * 1.12, 1.75, 0), 0.22, 2.85, 0.26, COOL, T_TRUSS, false);
            }
            r.box(at(root, 0, 3.15, 0), 2.55, 0.34, 0.55, WHITE, T_HULL, false);
            r.box(at(root, 0, 3.15, 0), 2.60, 0.10, 0.60, GOLD, T_LIGHTSTRIP, true);
            // Armored Drop Pod ready inside launch silo (or descending when firing)
            double podY = (age >= 0 && age < 16) ? 1.05 - age * age * 0.28 : 1.05;
            var pod = at(root, 0, podY, 0);
            r.box(pod, 0.85, 1.35, 0.85, WHITE, T_ARMOR, false);
            r.box(at(pod, 0, 0.78, 0), 0.62, 0.38, 0.62, COOL, T_SILVER, false);
            r.box(at(pod, 0, -0.68, 0), 0.92, 0.22, 0.92, WHITE, T_HAZARD, false);
            if (fx && age >= 0 && age < 16) {
                r.box(at(pod, 0, 1.8, 0), 0.35, 3.2, 0.35, CYAN, T_PLASMA, true);
            }
        }
    }

    // =========================================================================
    // GROUP C3: PLANETARY LOGISTICS SHUTTLE PAD (Concept C Top-Right)
    // =========================================================================
    public static void logisticsPad(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                                    double ticks, float age, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        int accent = m.mode() == LogisticsMode.SUPPLY ? GOLD : CYAN;

        // 3x3 Glowing Maglev Cargo Grid Deck with Hazard Apron
        r.box(at(root, 0, 0.20, 0), 3.15, 0.40, 3.15, WHITE, T_HAZARD, false);
        r.box(at(root, 0, 0.34, 0), 2.85, 0.22, 2.85, WHITE, T_HULL, false);
        for (int gx = -1; gx <= 1; gx++) {
            for (int gz = -1; gz <= 1; gz++) {
                r.box(at(root, gx * 0.88, 0.46, gz * 0.88), 0.74, 0.08, 0.74, WHITE, T_ARMOR, false);
                if (fx) r.box(at(root, gx * 0.88, 0.49, gz * 0.88), 0.78, 0.03, 0.78, accent, T_LIGHTSTRIP, true);
            }
        }
        // Twin Folding Articulated Cargo Loader Arms flanking the pad!
        double armSwing = 0.14 * sin(ticks * 0.05);
        for (int s = -1; s <= 1; s += 2) {
            var base = at(root, s * 1.48, 0.55, 0);
            r.box(base, 0.36, 0.42, 0.42, WHITE, T_HULL, false);
            var lower = new Matrix4f(base).translate(0, 0.18f, 0).rotateZ((float)(s * (0.42 + armSwing)));
            r.box(at(lower, 0, 0.55, 0), 0.18, 1.05, 0.20, WHITE, T_ARMOR, false);
            var upper = new Matrix4f(lower).translate(0, 1.05f, 0).rotateZ((float)(s * (-1.35 - armSwing * 0.8)));
            r.box(at(upper, 0, 0.45, 0), 0.15, 0.88, 0.16, COOL, T_SILVER, false);
            r.box(at(upper, 0, 0.92, 0), 0.26, 0.10, 0.28, accent, T_LIGHTSTRIP, true);
        }
        // Floating Holographic Cargo Transit Rings overhead
        if (fx) {
            r.ring(at(root, 0, 1.85 + 0.08 * sin(ticks * 0.07), 0), 0, 0.85, 0.06, 0.06, 20, T_LIGHTSTRIP, accent, true);
            r.ring(at(root, 0, 2.35 - 0.08 * sin(ticks * 0.07), 0), 0, 0.68, 0.05, 0.05, 20, T_LIGHTSTRIP, WHITE, true);
        }
    }

    // =========================================================================
    // GROUP C4: ORBITAL QUANTUM SUPPLY PORT (Concept C Bottom-Right)
    // =========================================================================
    public static void quantumSupplyPort(PoseStack pose, MultiBufferSource buffers, double ticks,
                                         boolean active, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // Octagonal Quantum Matter-Transceiver Base + 4 Arched Optical Fiber Manifold Conduits!
        r.octBase(root, 1.25, 0.44, T_HULL, CYAN, false);
        r.ring(root, 0.56, 0.82, 0.22, 0.20, 16, T_ARMOR, WHITE, false);
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2.0 + PI / 4.0;
            double ca = cos(a), sa = sin(a);
            r.strut(root, new Vec3(ca * 1.15, 0.40, sa * 1.15), new Vec3(ca * 1.05, 1.15, sa * 1.05), 0.22, WHITE, T_ARMOR, false);
            r.strut(root, new Vec3(ca * 1.05, 1.15, sa * 1.05), new Vec3(ca * 0.62, 1.25, sa * 0.62), 0.18, CYAN, T_LIGHTSTRIP, true);
        }
        // Concentric Spinning Holographic Data-Rings + Levitating Spinning Quantum Cube!
        if (fx) {
            r.ring(new Matrix4f(root).translate(0, 1.12f, 0).rotateY((float)(ticks * 0.05)), 0, 0.78, 0.06, 0.05, 24, T_LIGHTSTRIP, CYAN, true);
            r.ring(new Matrix4f(root).translate(0, 1.38f, 0).rotateY((float)(-ticks * 0.07)), 0, 0.58, 0.05, 0.05, 20, T_LIGHTSTRIP, AZURE, true);
            var cube = new Matrix4f(root).translate(0, (float)(1.92 + 0.14 * sin(ticks * 0.08)), 0)
                    .rotateY((float)(ticks * 0.045)).rotateX((float)(ticks * 0.032));
            r.box(cube, 0.62, 0.62, 0.62, CYAN, T_PLASMA, true);
            r.box(new Matrix4f(cube).scale(1.12f), 0.62, 0.62, 0.62, WHITE, T_TRUSS, false);
        }
    }

    // =========================================================================
    // GROUP D1: ANTI-GRAVITY CONSTRUCTION FIELD PYLON (Concept D #1)
    // =========================================================================
    public static void antigravPylon(PoseStack pose, MultiBufferSource buffers, double ticks,
                                     boolean active, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        r.octBase(root, 0.88, 0.42, T_HULL, CYAN, false);
        // Slender 4-block vertical armored levitation spire with glowing cyan core column!
        for (int i = 0; i < 4; i++) {
            var rib = radial(root, i * PI / 2.0 + PI / 4.0, 0.34, 2.25);
            r.box(rib, 0.18, 3.65, 0.22, WHITE, T_ARMOR, false);
        }
        r.box(at(root, 0, 2.15, 0), 0.32, 3.55, 0.32, active ? CYAN : DARK, T_PLASMA, active);
        // 4 Floating Tilted Silver Gyroscopic Anti-Gravity Rings bobbing & spinning around the spire!
        double[] ys = {1.15, 1.95, 2.75, 3.55};
        double[] rs = {0.72, 0.88, 0.78, 0.62};
        for (int i = 0; i < 4; i++) {
            double bob = active ? 0.12 * sin(ticks * 0.09 + i * 1.4) : 0;
            var rm = new Matrix4f(root).translate(0, (float)(ys[i] + bob), 0)
                    .rotateY((float)(ticks * (active ? 0.06 : 0.01) * (i % 2 == 0 ? 1 : -1.2)))
                    .rotateX((float)(i == 1 ? 0.32 : i == 2 ? -0.25 : 0.06));
            r.ring(rm, 0, rs[i], 0.12, 0.12, 16, T_SILVER, COOL, false);
            if (fx && active) r.ring(rm, 0, rs[i] + 0.05, 0.04, 0.05, 16, T_LIGHTSTRIP, CYAN, true);
        }
    }

    // =========================================================================
    // GROUP D2: BASE ENERGY SHIELD DOME PYLON (Concept D #2)
    // =========================================================================
    public static void shieldDomePylon(PoseStack pose, MultiBufferSource buffers, double ticks,
                                       boolean active, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // Heavy Armored Hexagonal Emitter Tower (4 blocks tall!)
        r.octBase(root, 1.05, 0.48, T_HULL, AZURE, true);
        r.box(at(root, 0, 1.65, 0), 1.18, 2.25, 1.18, WHITE, T_ARMOR, false);
        r.box(at(root, 0, 1.65, 0).rotateY((float)(PI * 0.25)), 1.18, 2.20, 1.18, WHITE, T_HULL, false);
        // 4 Angled Hexagonal Azure Prism Projectors crowning the tower!
        var crown = new Matrix4f(root).translate(0, 3.15f, 0).rotateY((float)(ticks * (active ? 0.025 : 0.005)));
        r.box(crown, 0.95, 0.95, 0.95, WHITE, T_ARMOR, false);
        for (int i = 0; i < 4; i++) {
            var emitter = new Matrix4f(crown).rotateY((float)(i * PI / 2.0)).translate(0.62f, 0.12f, 0).rotateZ(-0.42f);
            r.box(emitter, 0.34, 0.62, 0.62, WHITE, T_HULL, false);
            r.box(at(emitter, 0.18, 0, 0), 0.10, 0.46, 0.46, active ? AZURE : DARK, T_PLASMA, active);
        }
        // Top glowing azure force-field crown prism
        r.energyOrb(at(root, 0, 3.92, 0), active ? 0.48 : 0.30, AZURE, CYAN);
        if (fx && active) {
            r.ring(new Matrix4f(root).translate(0, 3.92f, 0).rotateY((float)(-ticks * 0.05)), 0, 0.85, 0.05, 0.06, 6, T_LIGHTSTRIP, CYAN, true);
        }
    }

    // =========================================================================
    // GROUP D3: STARSHIP AUTOMATED SERVICE PYLON (Concept D #3)
    // =========================================================================
    public static void shipServicePylon(PoseStack pose, MultiBufferSource buffers, double ticks,
                                        boolean active, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        r.octBase(root, 1.02, 0.44, T_HULL, EMERALD, true);
        // Slowly sweeping articulated industrial repair crane arm!
        double sweep = active ? sin(ticks * 0.03) * 0.65 : 0.15;
        double nod = active ? sin(ticks * 0.07) * 0.12 : 0;
        var turret = new Matrix4f(root).rotateY((float)sweep);
        r.box(at(turret, 0, 0.95, 0), 0.82, 0.95, 0.82, WHITE, T_ARMOR, false);
        var boom1 = new Matrix4f(turret).translate(0, 1.35f, -0.15f).rotateX((float)(-0.26 + nod));
        r.box(at(boom1, 0, 0.95, 0), 0.46, 1.95, 0.48, WHITE, T_ARMOR, false);
        r.box(at(boom1, 0, 0.95, 0), 0.52, 1.65, 0.24, COOL, T_TRUSS, false);
        var boom2 = new Matrix4f(boom1).translate(0, 1.88f, 0).rotateX((float)(1.35 - nod * 1.2));
        r.box(at(boom2, 0, 0.82, 0), 0.36, 1.65, 0.36, WHITE, T_HULL, false);
        // Diagnostic Emerald/Cyan Laser Emitter Head pointing downward!
        var head = new Matrix4f(boom2).translate(0, 1.65f, 0).rotateX(-1.08f);
        r.box(head, 0.44, 0.65, 0.44, COOL, T_SILVER, false);
        r.box(at(head, 0, -0.35, 0), 0.28, 0.14, 0.28, active ? EMERALD : DARK, T_PLASMA, active);
        if (fx && active) {
            additiveCylinder(buffers, head, -2.75f, 2.40f, 0.06f, 0.06f, 0x3effa8, ticks, 0.14, 0.08, 10, 0.4f);
            additiveFinBeam(buffers, head, -2.75f, 2.40f, 0.34f, 0.12f, 0x146648, ticks, 0.10, -0.04, 0.3f);
            r.ring(at(head, 0, -2.75, 0), 0, 0.55 + 0.18 * sin(ticks * 0.18), 0.05, 0.04, 16, T_LIGHTSTRIP, EMERALD, true);
        }
    }

    // =========================================================================
    // GROUP D4: ORBITAL WARP BEACON (Concept D #4)
    // =========================================================================
    public static void warpBeacon(PoseStack pose, MultiBufferSource buffers, double ticks,
                                  boolean active, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // Sleek 5-Block-High Needle-Like Obsidian-Titanium Twin-Prong Spacetime Spire!
        r.octBase(root, 0.98, 0.48, T_OBSIDIAN, VIOLET, false);
        for (int s = -1; s <= 1; s += 2) {
            r.strut(root, new Vec3(s * 0.58, 0.45, 0), new Vec3(s * 0.22, 4.85, 0), 0.28, WHITE, T_OBSIDIAN, false);
            r.strut(root, new Vec3(0, 0.45, s * 0.58), new Vec3(0, 4.45, s * 0.24), 0.22, WHITE, T_ARMOR, false);
        }
        // Central luminous violet-cyan spacetime fold crystal core
        r.box(at(root, 0, 2.55, 0), 0.24, 3.85, 0.24, active ? VIOLET : DARK, T_PLASMA, active);
        if (fx && active) {
            r.box(at(root, 0, 2.55, 0), 0.12, 3.95, 0.12, CYAN, T_PLASMA, true);
        }
        // Twin Nested Counter-Rotating Warp Rings orbiting near the spire apex!
        var apex = at(root, 0, 3.85, 0);
        var w1 = new Matrix4f(apex).rotateY((float)(ticks * 0.065)).rotateX(0.38f);
        var w2 = new Matrix4f(apex).rotateY((float)(-ticks * 0.085)).rotateZ(-0.46f);
        r.ring(w1, 0, 0.96, 0.12, 0.12, 20, T_SILVER, COOL, false);
        r.ring(w1, 0, 1.00, 0.04, 0.05, 20, T_LIGHTSTRIP, VIOLET, true);
        r.ring(w2, 0, 0.72, 0.10, 0.10, 18, T_OBSIDIAN, WHITE, false);
        r.ring(w2, 0, 0.76, 0.04, 0.05, 18, T_LIGHTSTRIP, CYAN, true);
    }

    // =========================================================================
    // GROUP D5: MINIATURE ARTIFICIAL SUN LAMP (Concept D #5)
    // =========================================================================
    public static void miniSunLamp(PoseStack pose, MultiBufferSource buffers, double ticks,
                                   boolean active, int light, int overlay, boolean fx) {
        var r = new SciFiMachineRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // Elegant Dark-Gold Tri-Claw Containment Cradle!
        r.octBase(root, 0.86, 0.36, T_BRASS, GOLD, false);
        r.box(at(root, 0, 0.95, 0), 0.42, 1.05, 0.42, WHITE, T_BRASS, false);
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2.0 + PI / 4.0;
            double ca = cos(a), sa = sin(a);
            r.strut(root, new Vec3(ca * 0.58, 0.36, sa * 0.58), new Vec3(ca * 0.38, 1.38, sa * 0.38), 0.14, WHITE, T_HULL, false);
            r.strut(root, new Vec3(ca * 0.38, 1.38, sa * 0.38), new Vec3(ca * 0.62, 1.95, sa * 0.62), 0.12, WHITE, T_BRASS, false);
        }
        // Radiant Miniature Golden Star Sphere suspended inside fine 3-axis stabilizer rings!
        var sunCenter = at(root, 0, 2.25 + 0.05 * sin(ticks * 0.08), 0);
        r.energyOrb(sunCenter, active ? 0.68 : 0.36, active ? IVORY : DARK, active ? GOLD : DARK);
        if (fx) {
            r.ring(new Matrix4f(sunCenter).rotateY((float)(ticks * 0.045)).rotateX(0.55f), 0, 0.95, 0.04, 0.04, 24, T_LIGHTSTRIP, GOLD, true);
            r.ring(new Matrix4f(sunCenter).rotateY((float)(-ticks * 0.055)).rotateZ(0.75f), 0, 0.84, 0.035, 0.035, 24, T_LIGHTSTRIP, IVORY, true);
            r.ring(new Matrix4f(sunCenter).rotateX((float)(ticks * 0.035)).rotateY(0.35f), 0, 1.05, 0.03, 0.03, 24, T_BRASS, WHITE, false);
        }
    }

    // Unified dispatch helper for SurfaceRenderer (all 7 Surface.Kind stations)
    public static void renderSurfaceStation(Surface.Kind kind, PoseStack pose, MultiBufferSource buffers,
                                            double ticks, boolean active, int light, int overlay, boolean fx) {
        switch (kind) {
            case ORBITAL_SUPPLY_PORT -> quantumSupplyPort(pose, buffers, ticks, active, light, overlay, fx);
            case WARP_BEACON -> warpBeacon(pose, buffers, ticks, active, light, overlay, fx);
            case ANTIGRAV_PYLON -> antigravPylon(pose, buffers, ticks, active, light, overlay, fx);
            case MINI_SUN_LAMP -> miniSunLamp(pose, buffers, ticks, active, light, overlay, fx);
            case SHIELD_DOME_PYLON -> shieldDomePylon(pose, buffers, ticks, active, light, overlay, fx);
            case SHIP_SERVICE_PYLON -> shipServicePylon(pose, buffers, ticks, active, light, overlay, fx);
            case ORBITAL_STRESS_TURBINE -> stressTurbine(pose, buffers, ticks, active ? 128f : 0f, light, overlay, fx);
        }
    }
}
