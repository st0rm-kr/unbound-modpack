package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.modmind.unbound_mega.machine.MachineEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static dev.modmind.unbound_mega.client.render.SpaceGeometry.*;
import static java.lang.Math.*;

/**
 * Phase 3: Monumental 1024x1024 PBR-textured & dual-pass emissive 3D renderer for colossal surface megastructures:
 * - Space Elevator Anchor Tower (7x7 base, 15-block cantilevered transfer ring, 16 guy-wires, 240-block tether)
 * - Mantle Piercing Megadrill (7x7 crimson-finned A-frame brutalist drill tower + magma plasma lance)
 * - Void Rift Anchor Spire (7x7 obsidian-titanium spire, levitating crystal pylons, overhead wormhole vortex)
 * - Armored Space Elevator Climber Cabin
 */
final class SurfaceMegaRenderer {
    private static final float TILE_STEP = 0.25f;
    private static final float UV_PAD = 0.0025f;
    private static final int WHITE = 0xffffffff;
    private static final int COOL  = 0xffdce8f4;
    private static final int DARK  = 0xff9fb0c2;
    private static final int CYAN  = 0xff62f0ff;
    private static final int GOLD  = 0xffffc442;
    private static final int IVORY = 0xfffff6cc;
    private static final int MAGMA = 0xffff5c18;
    private static final int VIOLET= 0xffb862ff;

    private final VertexConsumer solid;
    private final VertexConsumer glow;
    private final int light;
    private final int overlay;
    private final double time;
    private static final Vector3f SUN = new Vector3f(0.45f, 0.80f, 0.39f).normalize();

    private SurfaceMegaRenderer(MultiBufferSource buffers, int light, int overlay, double time, boolean fx) {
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
        float gain = 0.52f + 0.48f * max(0f, d) + 0.08f * max(0f, -ny);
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
                int ecol = fullbright ? color : WHITE;
                quad(glow, b, ecol, tile, LightTexture.FULL_BRIGHT, f[0], f[1], f[2], f[3], f[4], f[5], f[6]);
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

    private void strobe(Matrix4f m, int color, double phase) {
        double p = pow(max(0, cos(time * 0.22 + phase)), 10);
        double s = 0.24 + p * 0.22;
        box(m, s, s, s, p > 0.72 ? WHITE : color, T_LIGHTSTRIP, true);
    }

    private void ring(Matrix4f m, double y, double radius, double w, double h, int segs,
                      int tile, int trimTile, int accent, boolean trussUnder) {
        double step = 2 * PI / segs;
        double span = 2 * radius * tan(step * 0.5) + 0.05;
        var base = at(m, 0, y, 0);
        for (int i = 0; i < segs; i++) {
            var cell = radial(base, i * step, radius, 0);
            box(cell, w, h, span, WHITE, (i % 3 == 0) ? T_WINDOWS : tile, false);
            box(at(cell, 0, h * 0.56, 0), w * 0.9, 0.22, span, COOL, trimTile, false);
            box(at(cell, 0, -h * 0.56, 0), w * 0.9, 0.22, span, DARK, T_HULL, false);
            box(at(cell, w * 0.52, 0, 0), 0.14, h * 0.28, span * 0.92, accent, T_LIGHTSTRIP, true);
            if (trussUnder) {
                box(at(cell, 0, -h * 0.95, 0), w * 0.7, h * 0.85, span, COOL, T_TRUSS, false);
            }
        }
    }

    // =========================================================================
    // BLUEPRINT #1: MONUMENTAL 7x7 PROJECT UTOPIA SPACE ELEVATOR TOWER
    // =========================================================================
    static void spaceElevator(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                              double ticks, int light, int overlay, boolean fx) {
        var r = new SurfaceMegaRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        var dimension = m.getLevel().dimension();
        boolean rift = dimension == net.minecraft.world.level.Level.END
                || dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl.inDomain(dimension, false);
        boolean active = m.active() || rift;

        // 1. 7x7 Heavy Stepped Industrial Foundation Plinth (y = 0..2.4)
        r.box(at(root, 0, 0.55, 0), 6.95, 1.1, 6.95, WHITE, T_HAZARD, false);
        r.box(at(root, 0, 1.65, 0), 6.1, 1.1, 6.1, WHITE, T_HULL, false);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                // Heavy corner mooring piers with glowing docking pads
                r.box(at(root, sx * 2.75, 2.6, sz * 2.75), 1.45, 5.2, 1.45, WHITE, T_ARMOR, false);
                r.box(at(root, sx * 2.75, 5.35, sz * 2.75), 1.6, 0.45, 1.6, COOL, T_SILVER, false);
                r.strobe(at(root, sx * 2.75, 5.8, sz * 2.75), active ? CYAN : GOLD, (sx + sz) * 0.7);
            }
        }

        // 2. Central 42-block Project Utopia Multi-Column Spine (open X-truss core + 4 checkerboard titanium piers)
        for (int seg = 0; seg < 10; seg++) {
            double y = 3.2 + seg * 3.8;
            // Open skeletal X-truss core (alpha cutout!)
            r.box(at(root, 0, y, 0), 2.5, 3.78, 2.5, COOL, T_TRUSS, false);
            // 4 modular armored vertical columns
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    int hash = (seg * 5 + sx * 3 + sz) & 3;
                    int tile = hash == 0 ? T_WINDOWS : (hash == 1 ? T_HULL : T_ARMOR);
                    r.box(at(root, sx * 1.65, y, sz * 1.65), 1.25, 3.68, 1.25, WHITE, tile, false);
                }
            }
            if (seg % 2 == 0) {
                r.box(at(root, 0, y - 1.85, 0), 4.85, 0.55, 4.85, COOL, T_SILVER, false);
                r.box(at(root, 0, y - 1.85, 0), 4.98, 0.16, 4.98, active ? CYAN : GOLD, T_LIGHTSTRIP, true);
            }
        }

        // 3. Monumental Cantilevered Radial Transfer Ring Deck at y = 20 (Diameter = 15 blocks!)
        double deckY = 20.0;
        double deckR = 7.4;
        r.ring(root, deckY, deckR, 2.1, 1.45, 24, T_ARMOR, T_SILVER, active ? CYAN : GOLD, true);
        // Secondary upper control ring at y = 25.5
        r.ring(root, 25.5, 4.8, 1.35, 1.05, 16, T_WINDOWS, T_SILVER, IVORY, false);
        // 8 radial truss spokes + 4 protruding starship docking gantries + 16 diagonal tension guy-wires!
        for (int i = 0; i < 8; i++) {
            double a = i * PI / 4.0;
            double ca = cos(a), sa = sin(a);
            var spoke = radial(root, a, deckR * 0.5, deckY);
            r.box(spoke, deckR, 0.95, 1.05, COOL, T_TRUSS, false);
            r.box(at(spoke, 0, 0.56, 0), deckR, 0.18, 1.12, WHITE, T_HAZARD, false);
            // Diagonal tension cables: ring outer edge -> ground pier collar & upper Y=38 collar!
            Vec3 ringPt = new Vec3(ca * (deckR - 0.4), deckY, sa * (deckR - 0.4));
            Vec3 lowAnchor = new Vec3(ca * 2.9, 4.8, sa * 2.9);
            Vec3 highAnchor = new Vec3(ca * 1.9, 38.5, sa * 1.9);
            r.strut(root, ringPt, lowAnchor, 0.14, COOL, T_SILVER, false);
            r.strut(root, ringPt, highAnchor, 0.14, COOL, T_SILVER, false);
            // Protruding cantilevered docking arms on cardinal directions
            if (i % 2 == 0) {
                var arm = radial(root, a, deckR + 2.4, deckY);
                r.box(arm, 3.2, 0.65, 1.15, WHITE, T_HAZARD, false);
                r.box(at(arm, 0, 0.42, 0), 2.9, 0.14, 0.32, CYAN, T_LIGHTSTRIP, true);
                r.strobe(at(arm, 1.75, 0.65, 0), i % 4 == 0 ? CYAN : 0xffff3030, i);
            }
        }

        // 4. Upper Structural Crown Collar at y = 39
        r.box(at(root, 0, 39.2, 0), 4.9, 1.2, 4.9, COOL, T_SILVER, false);
        r.box(at(root, 0, 39.2, 0), 5.05, 0.25, 5.05, CYAN, T_LIGHTSTRIP, true);

        // 5. Armored Climber Cabin parked at lower embarkation bay (when not currently riding!)
        if (!m.traveling()) {
            r.drawCabin(at(root, 0, 2.2, 0), 0f);
        }

        // 6. Skyward Carbon-Nanotube Tether Cables soaring to orbit (240 blocks) or into End Rift Vortex (66 blocks)!
        if (active) {
            int tetherTop = rift ? 64 : 244;
            if (rift && fx) {
                var vm = at(root, 0, 64, 0);
                new SpaceGeometry(buffers.getBuffer(SpaceGeometry.solidLayer()),
                        buffers.getBuffer(SpaceGeometry.glowLayer()), vm, ticks).vortex(20);
            }
            for (int y = 40; y < tetherTop; y += 12) {
                double segH = min(12.0, tetherTop - y);
                double cy = y + segH * 0.5;
                // 4 parallel braided carbon-nanotube tether ribbons + open central rail
                r.box(at(root, 0, cy, 0), 2.8, segH, 2.8, WHITE, T_CABLES, false);
                r.box(at(root, 0, cy, 0), 1.15, segH, 1.15, COOL, T_TRUSS, false);
                // Periodic tension spreader collar + ascending kinetic telemetry beacon!
                if (y % 24 == 16) {
                    r.box(at(root, 0, y, 0), 3.3, 0.5, 3.3, COOL, T_SILVER, false);
                    if (fx && Math.floorMod((long)(ticks / 4) - (y / 12), 6) == 0) {
                        r.box(at(root, 0, y, 0), 3.55, 0.3, 3.55, rift ? VIOLET : CYAN, T_LIGHTSTRIP, true);
                    }
                }
            }
            // Ascending luminous climber counterweight along the tether
            double weightY = (rift ? 46 : 96) + (rift ? 14 : 68) * sin(ticks * 0.016);
            r.box(at(root, 0, weightY, 0), 3.4, 4.4, 3.4, WHITE, T_ARMOR, false);
            r.box(at(root, 0, weightY, 0), 3.65, 0.65, 3.65, GOLD, T_LIGHTSTRIP, true);
            // High-energy central laser guide beam
            if (fx) {
                r.box(at(root, 0, tetherTop * 0.5 + 10, 0), 0.28, tetherTop - 20, 0.28,
                        rift ? 0xbbac55ff : 0xaa62f0ff, T_PLASMA, true);
            }
        }
    }

    // =========================================================================
    // BLUEPRINT #1B: MATCHING ORBITAL SPACE ELEVATOR UPPER TERMINAL (P0)
    // =========================================================================
    static void spaceElevatorTerminal(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                                      double ticks, int light, int overlay, boolean fx) {
        var r = new SurfaceMegaRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // 1. Heavy 5x5 Armored Orbital Docking Collar Ring flush with station deck
        r.box(at(root, 0, 0.22, 0), 5.2, 0.45, 5.2, WHITE, T_HAZARD, false);
        r.box(at(root, 0, 0.65, 0), 4.6, 0.42, 4.6, WHITE, T_HULL, false);
        r.ring(root, 0.85, 2.75, 0.62, 0.55, 16, T_ARMOR, T_SILVER, CYAN, false);

        // 2. 4 Corner Braking & Mooring Gantry Columns + Overhead Winch Crown (y = 0.5..9.5)
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                r.box(at(root, sx * 2.05, 4.6, sz * 2.05), 0.72, 8.2, 0.72, WHITE, T_ARMOR, false);
                r.box(at(root, sx * 2.05, 4.6, sz * 2.05), 0.42, 7.6, 0.42, COOL, T_TRUSS, false);
                r.box(at(root, sx * 2.15, 4.6, sz * 2.15), 0.14, 7.2, 0.14, CYAN, T_LIGHTSTRIP, true);
                r.strobe(at(root, sx * 2.05, 9.0, sz * 2.05), CYAN, (sx + sz) * 0.6);
            }
        }
        // Overhead Tension Winch & Electromagnetic Brake Assembly
        r.box(at(root, 0, 8.4, 0), 4.7, 0.95, 4.7, WHITE, T_HULL, false);
        r.box(at(root, 0, 9.05, 0), 3.8, 0.55, 3.8, COOL, T_SILVER, false);
        r.box(at(root, 0, 8.4, 0), 4.86, 0.22, 4.86, CYAN, T_LIGHTSTRIP, true);
        // Spinning magnetic tether drum inside the crown
        var drum = new Matrix4f(root).translate(0, 7.3f, 0).rotateY((float)(ticks * 0.04));
        r.ring(drum, 0, 1.45, 0.45, 0.7, 12, T_BRASS, T_SILVER, GOLD, false);

        // 3. Parked Armored Climber Cabin inside the upper docking well
        if (!m.traveling()) {
            r.drawCabin(at(root, 0, 0.95, 0), 0f);
        }

        // 4. Downward Braided Carbon-Nanotube Tether plunging 192 blocks toward the host planet!
        for (int y = -12; y >= -192; y -= 12) {
            double cy = y + 6.0;
            r.box(at(root, 0, cy, 0), 2.5, 12.0, 2.5, WHITE, T_CABLES, false);
            r.box(at(root, 0, cy, 0), 1.05, 12.0, 1.05, COOL, T_TRUSS, false);
            if (y % 24 == 0) {
                r.box(at(root, 0, y, 0), 3.05, 0.46, 3.05, COOL, T_SILVER, false);
                if (fx && Math.floorMod((long)(ticks / 4) + (y / 12), 6) == 0) {
                    r.box(at(root, 0, y, 0), 3.28, 0.26, 3.28, CYAN, T_LIGHTSTRIP, true);
                }
            }
        }
        // Subtle center guide rail glow below deck
        if (fx) {
            r.box(at(root, 0, -96, 0), 0.24, 190, 0.24, 0x9962f0ff, T_PLASMA, true);
        }
    }

    // =========================================================================
    // BLUEPRINT #3 LEFT: 7x7 CRIMSON-FINNED MANTLE PIERCING MEGADRILL TOWER
    // =========================================================================
    static void mantleDrill(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                            double ticks, int light, int overlay, boolean fx) {
        var r = new SurfaceMegaRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // 1. 7x7 Brutalist Hazard & Gunmetal Base Collar
        r.box(at(root, 0, 0.6, 0), 6.95, 1.2, 6.95, WHITE, T_HAZARD, false);
        r.box(at(root, 0, 1.7, 0), 5.6, 1.0, 5.6, WHITE, T_HULL, false);

        // 2. 4 Heavy Angled A-Frame Buttress Legs bracing out to radius 5.4
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2.0 + PI / 4.0;
            double ca = cos(a), sa = sin(a);
            r.strut(root, new Vec3(ca * 5.2, 0.2, sa * 5.2), new Vec3(ca * 2.1, 16.5, sa * 2.1), 1.15, WHITE, T_HULL, false);
            r.strut(root, new Vec3(ca * 4.4, 0.2, sa * 4.4), new Vec3(ca * 1.9, 12.0, sa * 1.9), 0.72, COOL, T_TRUSS, false);
            r.box(at(root, ca * 5.2, 0.6, sa * 5.2), 1.8, 1.2, 1.8, WHITE, T_HAZARD, false);
            r.strobe(at(root, ca * 5.2, 1.5, sa * 5.2), MAGMA, i);
        }

        // 3. Central Heavy Industrial Drill Tower (y = 2..36)
        for (int seg = 0; seg < 9; seg++) {
            double y = 3.8 + seg * 3.8;
            r.box(at(root, 0, y, 0), 3.1, 3.75, 3.1, COOL, T_TRUSS, false);
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    r.box(at(root, sx * 1.75, y, sz * 1.75), 1.1, 3.65, 1.1, WHITE, seg % 2 == 0 ? T_HULL : T_ARMOR, false);
                }
            }
            if (seg % 2 == 0) {
                r.box(at(root, 0, y - 1.85, 0), 4.6, 0.65, 4.6, WHITE, T_BRASS, false);
            }
        }

        // 4. 6 Massive Crimson Radiator Fin Wings (Blueprint #3 Left signature!)
        for (int i = 0; i < 6; i++) {
            double a = i * PI / 3.0;
            double ca = cos(a), sa = sin(a);
            var fin = radial(root, a, 4.2, 23.0);
            r.box(fin, 4.8, 16.5, 0.65, WHITE, T_RADIATOR, false);
            r.box(at(fin, 0, 8.4, 0), 5.2, 0.55, 0.9, WHITE, T_BRASS, false);
            r.box(at(fin, 0, -8.4, 0), 5.2, 0.55, 0.9, WHITE, T_BRASS, false);
            r.strut(root, new Vec3(ca * 6.4, 15.2, sa * 6.4), new Vec3(ca * 2.1, 35.5, sa * 2.1), 0.16, COOL, T_SILVER, false);
            r.strobe(at(fin, 2.5, 8.9, 0), GOLD, i * 0.9);
        }

        // 5. Twin Counter-Rotating Brass Containment Rings
        double spin = m.active() ? ticks * 0.065 : ticks * 0.014;
        r.ring(new Matrix4f(root).rotateY((float)spin), 16.0, 5.1, 1.1, 1.15, 20, T_BRASS, T_SILVER, MAGMA, false);
        r.ring(new Matrix4f(root).rotateY((float)-spin * 1.2f), 29.0, 4.5, 0.95, 1.0, 18, T_HULL, T_BRASS, GOLD, false);

        // 6. Rotating Heavy Metallic Helical Drill Shaft + Armored Auger Head (replaces solid orange laser!)
        if (m.built()) {
            double age = max(0, ticks - m.deployTick());
            double drop = 160.0 * (1.0 - pow(min(1.0, age / 35.0), 3));
            double augerSpin = ticks * (m.active() ? 0.24 : 0.06);
            var shaftRoot = new Matrix4f(root).translate(0, (float)drop, 0).rotateY((float)augerSpin);
            // Multi-segment gunmetal + brass armored drill shaft soaring from bore into orbit (-18..+196)
            for (int seg = -2; seg < 24; seg++) {
                double sy = seg * 8.0 + 4.0;
                r.box(at(shaftRoot, 0, sy, 0), 1.38, 7.92, 1.38, WHITE, seg % 2 == 0 ? T_HULL : T_ARMOR, false);
                // Heavy brass torque coupling collar every segment
                r.box(at(shaftRoot, 0, sy - 3.6, 0), 1.82, 0.72, 1.82, WHITE, T_BRASS, false);
                // 4 Helical spiral steel auger blades wrapping the drill shaft!
                if (seg < 12) {
                    for (int blade = 0; blade < 4; blade++) {
                        double ba = blade * PI / 2.0 + seg * 0.52;
                        var bm = new Matrix4f(shaftRoot).translate(0, (float)sy, 0)
                                .rotateY((float)ba).translate(0.95f, 0, 0).rotateZ(0.42f);
                        r.box(bm, 0.52, 4.6, 0.26, COOL, T_SILVER, false);
                        if (fx && blade % 2 == 0) {
                            r.box(at(bm, 0.22, 0, 0), 0.10, 4.2, 0.12, MAGMA, T_LIGHTSTRIP, true);
                        }
                    }
                }
            }
            // Stepped Conical Armored Drill Bit plunging into the ground bore mouth (y = -4..+6)
            for (int tier = 0; tier < 5; tier++) {
                double ty = 5.0 - tier * 1.8;
                double tw = 2.6 - tier * 0.42;
                var bit = new Matrix4f(shaftRoot).translate(0, (float)ty, 0).rotateY((float)(tier * 0.4));
                r.box(bit, tw, 1.55, tw, WHITE, tier % 2 == 0 ? T_HULL : T_BRASS, false);
                if (fx && tier >= 2) {
                    r.box(bit, tw + 0.18, 0.22, tw + 0.18, MAGMA, T_LIGHTSTRIP, true);
                }
            }
            // Subtle magma thermal sparks & thin energy vein inside the bore mouth
            if (fx) {
                for (int k = 0; k < 3; k++) {
                    double f = (k + ticks * 0.05) % 3 / 3.0;
                    r.ring(at(root, 0, drop + 1.5 + f * 18.0, 0), 0, 2.15 + (1 - f) * 0.9, 0.16, 0.18, 16, T_BRASS, T_SILVER, MAGMA, false);
                }
            }
        }
    }

    // =========================================================================
    // BLUEPRINT #3 RIGHT: 7x7 OBSIDIAN-TITANIUM VOID RIFT ANCHOR SPIRE
    // =========================================================================
    static void riftTap(PoseStack pose, MultiBufferSource buffers, MachineEntity m,
                        double ticks, int light, int overlay, boolean fx) {
        var r = new SurfaceMegaRenderer(buffers, light, overlay, ticks, fx);
        var root = new Matrix4f(pose.last().pose());

        // 1. 7x7 Obsidian-Tech Anchor Pedestal
        r.box(at(root, 0, 0.65, 0), 6.95, 1.3, 6.95, WHITE, T_OBSIDIAN, false);
        r.box(at(root, 0, 1.85, 0), 5.4, 1.1, 5.4, WHITE, T_HULL, false);

        // 2. 4 Razor-Sharp Obsidian Corner Buttress Towers + Open Skeletal Core (y = 2..42)
        for (int seg = 0; seg < 10; seg++) {
            double y = 3.9 + seg * 3.8;
            double taper = 1.0 - seg * 0.042;
            r.box(at(root, 0, y, 0), 2.4 * taper, 3.76, 2.4 * taper, COOL, T_TRUSS, false);
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    r.box(at(root, sx * 2.15 * taper, y, sz * 2.15 * taper),
                            1.15 * taper, 3.68, 1.15 * taper, WHITE, T_OBSIDIAN, false);
                }
            }
            if (seg % 3 == 0) {
                r.box(at(root, 0, y - 1.8, 0), 4.6 * taper, 0.5, 4.6 * taper, COOL, T_SILVER, false);
                r.box(at(root, 0, y - 1.8, 0), 4.8 * taper, 0.18, 4.8 * taper, VIOLET, T_LIGHTSTRIP, true);
            }
        }

        // 3. 3 Counter-Rotating Quantum Containment Rings
        double spin = m.active() ? ticks * 0.055 : ticks * 0.015;
        for (int i = -1; i <= 1; i++) {
            double ry = 22.0 + i * 7.5;
            double rad = 5.8 - abs(i) * 0.85;
            var rm = new Matrix4f(root).translate(0, (float)ry, 0)
                    .rotateY((float)(spin * (i == 0 ? 1.0 : -1.25)))
                    .rotateX((float)(i * 0.22));
            r.ring(rm, 0, rad, 0.85, 0.9, 20, T_OBSIDIAN, T_SILVER, i == 0 ? VIOLET : CYAN, false);
        }

        // 4. 6 Levitating Glowing Crystalline Focus Pylons orbiting the spire (Blueprint #3 Right signature!)
        for (int k = 0; k < 6; k++) {
            double a = k * PI / 3.0 + ticks * 0.012;
            double bob = 28.0 + 1.8 * sin(ticks * 0.07 + k * 1.1);
            var pylon = radial(root, a, 6.2, bob);
            r.box(pylon, 1.25, 5.2, 1.25, WHITE, T_OBSIDIAN, false);
            r.box(at(pylon, 0, 3.1, 0).rotateX(0.78f).rotateZ(0.78f), 1.1, 1.1, 1.1, VIOLET, T_PLASMA, true);
            r.box(at(pylon, 0, -3.1, 0).rotateX(0.78f).rotateZ(0.78f), 0.8, 0.8, 0.8, CYAN, T_PLASMA, true);
            if (fx) {
                r.strut(root, new Vec3(cos(a) * 5.6, bob, sin(a) * 5.6), new Vec3(0, 34.0, 0), 0.12, CYAN, T_PLASMA, true);
            }
        }

        // 5. Obsidian-Titanium Mechanical Quantum Spear piercing into the 24-block Overhead Wormhole Vortex!
        if (m.built()) {
            double age = max(0, ticks - m.deployTick());
            double drop = 120.0 * (1.0 - pow(min(1.0, age / 35.0), 3));
            if (fx) {
                var vm = at(root, 0, 58.0, 0);
                new SpaceGeometry(buffers.getBuffer(SpaceGeometry.solidLayer()),
                        buffers.getBuffer(SpaceGeometry.glowLayer()), vm, ticks).vortex(24.0);
            }
            double spearSpin = ticks * (m.active() ? 0.09 : 0.025);
            var spearRoot = new Matrix4f(root).translate(0, (float)drop, 0).rotateY((float)spearSpin);
            // Multi-segment skeletal obsidian-titanium lance shaft (y = 2..54)
            for (int seg = 0; seg < 11; seg++) {
                double sy = 4.5 + seg * 4.8;
                double taper = 1.0 - seg * 0.045;
                // Open metallic X-truss core + 4 razor obsidian armored edge fins
                r.box(at(spearRoot, 0, sy, 0), 1.05 * taper, 4.72, 1.05 * taper, COOL, T_TRUSS, false);
                for (int fin = 0; fin < 4; fin++) {
                    double fa = fin * PI / 2.0;
                    var fm = radial(spearRoot, fa, 0.85 * taper, sy);
                    r.box(fm, 0.52 * taper, 4.55, 0.22 * taper, WHITE, T_OBSIDIAN, false);
                    if (fx) {
                        r.box(at(fm, 0.26 * taper, 0, 0), 0.08, 4.2, 0.08, fin % 2 == 0 ? VIOLET : CYAN, T_LIGHTSTRIP, true);
                    }
                }
                // Counter-rotating silver-obsidian harmonic stabilizer rings along the lance
                if (seg % 2 == 1) {
                    var rm = new Matrix4f(root).translate(0, (float)(drop + sy), 0)
                            .rotateY((float)(-spearSpin * 1.6 + seg));
                    r.ring(rm, 0, 1.85 * taper, 0.32, 0.34, 12, T_OBSIDIAN, T_SILVER, CYAN, false);
                }
            }
            // Razor tapered metallic spear tip penetrating directly into the wormhole eye (y = 55..65)
            for (int tip = 0; tip < 4; tip++) {
                double ty = 55.5 + tip * 2.3;
                double tw = 1.15 - tip * 0.24;
                r.box(at(spearRoot, 0, ty, 0), tw, 2.25, tw, WHITE, tip % 2 == 0 ? T_SILVER : T_OBSIDIAN, false);
            }
            // Thin swirling violet & cyan quantum filament arcs orbiting the metal spear
            if (fx) {
                for (int k = 0; k < 2; k++) {
                    double a = ticks * 0.14 + k * PI;
                    Vec3 p0 = new Vec3(cos(a) * 1.4, drop + 8, sin(a) * 1.4);
                    Vec3 p1 = new Vec3(cos(a + 2.1) * 1.1, drop + 32, sin(a + 2.1) * 1.1);
                    Vec3 p2 = new Vec3(cos(a + 4.2) * 0.6, drop + 58, sin(a + 4.2) * 0.6);
                    r.strut(root, p0, p1, 0.10, k == 0 ? VIOLET : CYAN, T_PLASMA, true);
                    r.strut(root, p1, p2, 0.09, k == 0 ? CYAN : VIOLET, T_PLASMA, true);
                }
            }
        }
    }

    // =========================================================================
    // ARMORED PROJECT UTOPIA SPACE ELEVATOR CLIMBER CABIN
    // =========================================================================
    static void cabin(PoseStack pose, MultiBufferSource buffers, double ticks, float speed,
                      int light, int overlay, boolean fx) {
        var r = new SurfaceMegaRenderer(buffers, light, overlay, ticks, fx);
        r.drawCabin(new Matrix4f(pose.last().pose()), speed);
    }

    private void drawCabin(Matrix4f base, float speed) {
        // Sleek armored capsule body (2.4 x 3.2 x 2.4) clad in Titanium Armor + Panoramic Glass Band
        box(at(base, 0, 1.6, 0), 2.35, 3.1, 2.35, WHITE, T_ARMOR, false);
        box(at(base, 0, 1.85, 0), 2.46, 1.15, 2.46, WHITE, T_GLASS, false);
        // Upper & lower brushed silver clamp rings
        box(at(base, 0, 3.2, 0), 2.6, 0.42, 2.6, COOL, T_SILVER, false);
        box(at(base, 0, 0.15, 0), 2.6, 0.42, 2.6, WHITE, T_HAZARD, false);
        // Glowing cyan magnetic guide shoes at all 4 corners
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                box(at(base, sx * 1.32, 1.6, sz * 1.32), 0.28, 2.8, 0.28, COOL, T_SILVER, false);
                box(at(base, sx * 1.36, 1.6, sz * 1.36), 0.14, 2.4, 0.14, CYAN, T_LIGHTSTRIP, true);
                if (abs(speed) > 0.04f) {
                    box(at(base, sx * 1.1, speed > 0 ? -0.9 : 4.2, sz * 1.1),
                            0.24, min(3.2, abs(speed) * 2.2), 0.24, CYAN, T_PLASMA, true);
                }
            }
        }
    }

    // =========================================================================
    // NETHER-SIDE COLOSSAL MANTLE MEGADRILL PIERCING COLUMN (y = 0..132)
    // =========================================================================
    static void netherDrillColumn(PoseStack pose, MultiBufferSource buffers, double ticks, boolean fx) {
        var r = new SurfaceMegaRenderer(buffers, LightTexture.FULL_BRIGHT,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        double augerSpin = ticks * 0.16;
        var shaftRoot = new Matrix4f(root).rotateY((float)augerSpin);

        // Colossal 2.6-block-wide armored gunmetal & brass torque shaft plunging from Nether roof (y=132) into lava ocean (y=0)!
        for (int seg = 0; seg < 17; seg++) {
            double sy = seg * 8.0 + 4.0;
            r.box(at(shaftRoot, 0, sy, 0), 2.55, 7.92, 2.55, WHITE, seg % 2 == 0 ? T_HULL : T_ARMOR, false);
            r.box(at(shaftRoot, 0, sy - 3.6, 0), 3.35, 0.95, 3.35, WHITE, T_BRASS, false);
            // 4 Huge helical spiral titanium auger blades with incandescent magma cutting edges
            for (int blade = 0; blade < 4; blade++) {
                double ba = blade * PI / 2.0 + seg * 0.52;
                var bm = new Matrix4f(shaftRoot).translate(0, (float)sy, 0)
                        .rotateY((float)ba).translate(1.85f, 0, 0).rotateZ(0.42f);
                r.box(bm, 0.95, 5.4, 0.36, COOL, T_SILVER, false);
                if (fx && blade % 2 == 0) {
                    r.box(at(bm, 0.42, 0, 0), 0.16, 4.9, 0.18, MAGMA, T_LIGHTSTRIP, true);
                }
            }
        }
        // Overhead Nether Roof Breach Collar at y = 118 (crimson radiator fins + spinning containment rings)
        r.ring(new Matrix4f(root).rotateY((float)(-ticks * 0.04)), 118.0, 6.2, 1.35, 1.5, 20, T_BRASS, T_SILVER, MAGMA, false);
        r.ring(new Matrix4f(root).rotateY((float)(ticks * 0.06)), 114.0, 4.8, 0.95, 1.1, 18, T_HULL, T_BRASS, GOLD, false);
        // Lava-Sea Impact Vortex Collar at y = 33 (thermal extraction stabilization rings)
        r.ring(new Matrix4f(root).rotateY((float)(-ticks * 0.07)), 33.5, 5.4, 1.15, 1.2, 20, T_BRASS, T_SILVER, MAGMA, false);
        r.ring(new Matrix4f(root).rotateY((float)(ticks * 0.09)), 36.0, 4.1, 0.75, 0.85, 18, T_HULL, T_BRASS, GOLD, false);
        // Additive molten-amber superheated magma thermal sheath along the bore shaft (Iris bloom-native!)
        if (fx) {
            SciFiMachineRenderer.additiveFinBeam(buffers, root, 2f, 124f, 3.6f, 3.6f, 0x8a2c06, ticks, -0.06, 0.02, 0.05f);
            SciFiMachineRenderer.additiveCylinder(buffers, root, 2f, 124f, 2.05f, 2.05f, 0xc85c10, ticks, -0.10, -0.04, 16, 0.08f);
            for (int k = 0; k < 5; k++) {
                float ry = (float)((ticks * 0.9 + k * 25.0) % 120.0) + 4f;
                SciFiMachineRenderer.additiveCylinder(buffers, root, ry, 0.72f, 4.35f, 4.55f, 0xff8c1c, ticks, 0.14, 0.05, 18, 0.9f);
            }
        }
    }

    // =========================================================================
    // OVERWORLD-SIDE COLOSSAL MANTLE MEGADRILL SHAFT (Nether-placed anchor -> Overworld x8,z8, NO tower!)
    // =========================================================================
    static void overworldDrillColumn(PoseStack pose, MultiBufferSource buffers, double ticks, int groundY, boolean fx) {
        var r = new SurfaceMegaRenderer(buffers, LightTexture.FULL_BRIGHT,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        double augerSpin = ticks * 0.16;
        var shaftRoot = new Matrix4f(root).rotateY((float)augerSpin);

        int minY = Math.max(-64, groundY - 48);
        int maxY = Math.min(312, groundY + 184);
        // Colossal rotating armored helical planetary drill shaft plunging from orbit straight into the ground (NO tower!)
        for (int sy = minY; sy < maxY; sy += 8) {
            double cy = sy + 4.0;
            r.box(at(shaftRoot, 0, cy, 0), 2.55, 7.92, 2.55, WHITE, ((sy >> 3) & 1) == 0 ? T_HULL : T_ARMOR, false);
            r.box(at(shaftRoot, 0, cy - 3.6, 0), 3.35, 0.95, 3.35, WHITE, T_BRASS, false);
            for (int blade = 0; blade < 4; blade++) {
                double ba = blade * PI / 2.0 + (sy >> 3) * 0.52;
                var bm = new Matrix4f(shaftRoot).translate(0, (float)cy, 0)
                        .rotateY((float)ba).translate(1.85f, 0, 0).rotateZ(0.42f);
                r.box(bm, 0.95, 5.4, 0.36, COOL, T_SILVER, false);
                if (fx && blade % 2 == 0) {
                    r.box(at(bm, 0.42, 0, 0), 0.16, 4.9, 0.18, MAGMA, T_LIGHTSTRIP, true);
                }
            }
        }
        // Ground-impact borehole shockwave containment rings hugging the surface (no tower!)
        r.ring(new Matrix4f(root).rotateY((float)(-ticks * 0.08)), groundY + 1.4, 5.2, 1.05, 1.1, 20, T_BRASS, T_SILVER, MAGMA, false);
        r.ring(new Matrix4f(root).rotateY((float)(ticks * 0.11)), groundY + 3.8, 3.9, 0.72, 0.80, 18, T_HULL, T_BRASS, GOLD, false);
        // High-altitude atmospheric entry plasma stabilization collars
        r.ring(new Matrix4f(root).rotateY((float)(-ticks * 0.05)), groundY + 46.0, 5.6, 1.15, 1.3, 20, T_BRASS, T_SILVER, MAGMA, false);
        r.ring(new Matrix4f(root).rotateY((float)(ticks * 0.06)), groundY + 86.0, 4.8, 0.95, 1.1, 18, T_HULL, T_BRASS, GOLD, false);
        if (fx) {
            float startY = (float)(groundY - 12);
            float colH = (float)(maxY - startY);
            SciFiMachineRenderer.additiveFinBeam(buffers, root, startY, colH, 3.8f, 3.4f, 0x802808, ticks, 0.08, 0.02, 0.04f);
            SciFiMachineRenderer.additiveCylinder(buffers, root, startY, colH, 2.05f, 2.05f, 0xc45812, ticks, 0.12, -0.04, 16, 0.06f);
            for (int k = 0; k < 6; k++) {
                float ry = groundY + 1.5f + (float)((ticks * 1.1 + k * 24.0) % 144.0);
                SciFiMachineRenderer.additiveCylinder(buffers, root, ry, 0.75f, 4.45f, 4.65f, 0xff8c1c, ticks, -0.14, 0.05, 18, 0.9f);
            }
        }
    }

    // =========================================================================
    // ORBITAL STATION COAXIAL 3D ROTATING DRILL (ZERO-CLIPPING INSIDE 9x9 / r>=5.5 HOLLOW BORE!)
    // Origin is the TOP of the hollow bore (y=0); drill extends cleanly DOWNWARD (y = 0..-240).
    // =========================================================================
    static void orbitalDrillColumn(PoseStack pose, MultiBufferSource buffers, double ticks, boolean mantle, boolean fx) {
        var r = new SurfaceMegaRenderer(buffers, LightTexture.FULL_BRIGHT,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, ticks, fx);
        var root = new Matrix4f(pose.last().pose());
        double augerSpin = ticks * (mantle ? 0.16 : -0.12);
        var shaftRoot = new Matrix4f(root).rotateY((float)augerSpin);

        int shaftTint = mantle ? WHITE : 0xffd2d8ff;
        int trimTile = mantle ? T_BRASS : T_OBSIDIAN;
        int accentColor = mantle ? MAGMA : VIOLET;
        int bladeGlowColor = mantle ? MAGMA : CYAN;

        // 28 segments plunging straight down 224 blocks from the bore throat (y=0 down to y=-224).
        // Outer blade radius ~2.45 blocks => >3.0 blocks radial clearance inside r>=5.5 hollow shaft!
        for (int seg = 0; seg < 28; seg++) {
            double cy = -4.0 - seg * 8.0;
            r.box(at(shaftRoot, 0, cy, 0), 2.35, 7.90, 2.35, shaftTint, seg % 2 == 0 ? T_HULL : T_ARMOR, false);
            r.box(at(shaftRoot, 0, cy + 3.6, 0), 3.10, 0.90, 3.10, shaftTint, trimTile, false);
            for (int blade = 0; blade < 4; blade++) {
                double ba = blade * PI / 2.0 + seg * (mantle ? 0.52 : -0.48);
                var bm = new Matrix4f(shaftRoot).translate(0, (float)cy, 0)
                        .rotateY((float)ba).translate(1.75f, 0, 0).rotateZ(mantle ? 0.40f : -0.36f);
                r.box(bm, 0.88, 5.2, 0.34, COOL, mantle ? T_SILVER : T_OBSIDIAN, false);
                if (fx && blade % 2 == 0) {
                    r.box(at(bm, 0.38, 0, 0), 0.15, 4.7, 0.17, bladeGlowColor, T_LIGHTSTRIP, true);
                }
            }
        }
        // Coaxial stabilization collars inside & just below the bore (max outer radius 4.0 < 5.5!)
        r.ring(new Matrix4f(root).rotateY((float)(-ticks * 0.06)), -6.0, 3.85, 0.65, 0.80, 20, trimTile, T_SILVER, accentColor, false);
        r.ring(new Matrix4f(root).rotateY((float)(ticks * 0.08)), -22.0, 3.85, 0.65, 0.80, 20, T_HULL, trimTile, bladeGlowColor, false);
        r.ring(new Matrix4f(root).rotateY((float)(-ticks * 0.05)), -44.0, 4.40, 0.85, 0.95, 22, trimTile, T_SILVER, accentColor, false);
        r.ring(new Matrix4f(root).rotateY((float)(ticks * 0.07)), -96.0, 4.20, 0.80, 0.90, 20, T_HULL, trimTile, bladeGlowColor, false);

        if (fx) {
            int outerRgb = mantle ? 0x8a2c06 : 0x5c20c8;
            int innerRgb = mantle ? 0xc85c10 : 0x4ad8ff;
            int pulseRgb = mantle ? 0xff8c1c : 0xb05cff;
            SciFiMachineRenderer.additiveFinBeam(buffers, root, -228f, 228f, 3.15f, 3.15f, outerRgb, ticks, mantle ? -0.07 : 0.08, 0.02, 0.05f);
            SciFiMachineRenderer.additiveCylinder(buffers, root, -228f, 228f, 1.85f, 1.85f, innerRgb, ticks, mantle ? -0.11 : 0.12, -0.04, 16, 0.08f);
            for (int k = 0; k < 7; k++) {
                float phase = (float)((ticks * 0.85 + k * 32.0) % 216.0);
                float ry = -220f + phase;
                SciFiMachineRenderer.additiveCylinder(buffers, root, ry, 0.68f, 3.95f, 4.10f, pulseRgb, ticks, 0.14, 0.05, 18, 0.9f);
            }
        }
    }

    // =========================================================================
    // PLAN 3 · WORMHOLE RING-TO-RIFT DUAL-LAYER COUPLING SPECTACLE (NO NEEDLE!)
    // Origin is the exact center of the superconducting vertical ring (XY plane, axis facing -Z).
    // Layer 1: Translucent focus singularity + 8 radial magnetic clamp beams + cracking void arcs + downward conduit to drill bore.
    // Layer 2: Colossal 3D spinning Void Rift at z = -82 held open by 8 conical ring-to-rift focusing beams,
    //          primary axial spacetime anchor beam, twin counter-rotating double-helix siphon streams & pulsing containment hoops!
    // =========================================================================
    static void wormholeRingSpectacle(PoseStack pose, MultiBufferSource buffers, double ticks, float ringInnerRadius, boolean fx) {
        if (!fx) return;
        var root = new Matrix4f(pose.last().pose());
        double riftZ = -82.0;
        double clampR = Math.max(12.0, ringInnerRadius - 0.35);

        // 1. Central Semi-Transparent Subspace Focus Singularity inside the Ring (0,0,0) — see-through!
        for (int i = 0; i < 3; i++) {
            float rRing = 4.4f + i * 1.9f;
            int col = i % 2 == 0 ? 0x9b4dff : 0x52e8ff;
            var hm = new Matrix4f(root)
                    .rotateZ((float)(ticks * (i % 2 == 0 ? 0.045 : -0.038) + i * 1.1))
                    .rotateX((float)(PI / 2.0 + 0.24 * sin(ticks * 0.03 + i * 2.1)))
                    .rotateY((float)(0.22 * cos(ticks * 0.025 + i)));
            SciFiMachineRenderer.additiveCylinder(buffers, hm, -0.22f, 0.44f, rRing, rRing, col, ticks, 0.12, 0.06, 28, 0.4f);
        }
        // Subtle glowing focal core (small translucent diamond-glow so players still look right through the ring!)
        var coreM = new Matrix4f(root).rotateX((float)(PI / 2.0));
        SciFiMachineRenderer.additiveCylinder(buffers, coreM, -1.8f, 3.6f, 0.1f, 2.3f, 0x7e38ff, ticks, 0.15, 0.10, 16, 0.4f);
        SciFiMachineRenderer.additiveCylinder(buffers, coreM, -1.2f, 2.4f, 1.5f, 0.1f, 0x62f4ff, ticks, -0.18, -0.12, 16, 0.4f);

        // 2. Eight Radial Magnetic Containment Laser Beams (Ring Clamps -> Central Focus) + Conical Focusing Array (Ring Clamps -> Forward Void Rift)
        for (int k = 0; k < 8; k++) {
            double a = k * PI / 4.0;
            double cx = cos(a) * clampR;
            double cy = sin(a) * clampR;
            Vec3 clampPt = new Vec3(cx, cy, 0.0);
            Vec3 focusEdge = new Vec3(cos(a) * 1.8, sin(a) * 1.8, 0.0);
            // Radial containment beam locking the central focus field
            beamBetween(buffers, root, clampPt, focusEdge, 0.48f, 0.22f, k % 2 == 0 ? 0x9a4aff : 0x45e6ff, ticks, 0.22, 0.05);
            beamBetween(buffers, root, clampPt, focusEdge, 0.16f, 0.09f, 0xd8f8ff, ticks, 0.35, -0.04);

            // Conical focusing beam reaching forward to pry open & anchor the outer rim of the colossal Void Rift!
            double riftRimR = 23.5 + 1.5 * sin(ticks * 0.06 + k);
            Vec3 clampFront = new Vec3(cos(a) * (clampR - 0.3), sin(a) * (clampR - 0.3), -2.2);
            Vec3 riftRimPt = new Vec3(cos(a + 0.10 * sin(ticks * 0.02)) * riftRimR,
                    sin(a + 0.10 * sin(ticks * 0.02)) * riftRimR, riftZ + 2.5);
            beamBetween(buffers, root, clampFront, riftRimPt, 0.42f, 0.78f, k % 2 == 0 ? 0x6f2eff : 0x32c8ff, ticks, -0.14, 0.03);
            beamBetween(buffers, root, clampFront, riftRimPt, 0.14f, 0.22f, 0xb8f6ff, ticks, -0.22, -0.02);

            // Dynamic crackling high-voltage electric arcs jumping from alternating ring clamps into the central focus singularity
            if (((int)floor(ticks * 0.35) + k) % 2 == 0) {
                Vec3 prev = clampPt;
                int steps = 6;
                for (int s = 1; s <= steps; s++) {
                    double t = s / (double)steps;
                    double jitter = (s < steps ? (1.0 - Math.abs(t - 0.5) * 1.6) : 0.0);
                    double j1 = sin(floor(ticks * 0.85) * 19.3 + k * 7.1 + s * 13.7) * 1.45 * jitter;
                    double j2 = cos(floor(ticks * 0.85) * 23.1 + k * 5.3 + s * 11.1) * 1.25 * jitter;
                    Vec3 next = new Vec3(
                            cx * (1.0 - t) + (-sin(a) * j1),
                            cy * (1.0 - t) + (cos(a) * j1),
                            j2
                    );
                    beamBetween(buffers, root, prev, next, 0.18f, 0.16f, s % 2 == 0 ? 0x9cf8ff : 0xc068ff, ticks, 0.6, 0.0);
                    prev = next;
                }
            }
        }

        // 3. Downward Energy Transfer Conduit: Ring Center (y = -2.2) -> Top of Hollow Drill Bore (y = -23.5)
        SciFiMachineRenderer.additiveFinBeam(buffers, root, -24.0f, 22.0f, 1.55f, 1.95f, 0x7b32ff, ticks, 0.18, 0.04, 0.10f);
        SciFiMachineRenderer.additiveCylinder(buffers, root, -24.0f, 22.0f, 0.65f, 0.85f, 0x6ef4ff, ticks, 0.26, -0.06, 16, 0.14f);
        for (int p = 0; p < 3; p++) {
            float py = -2.5f - (float)((ticks * 0.65 + p * 7.0) % 21.0);
            SciFiMachineRenderer.additiveCylinder(buffers, root, py, 0.45f, 2.2f, 2.3f, 0x90f4ff, ticks, 0.15, 0.08, 16, 0.6f);
        }

        // 4. Primary Axial Spacetime Anchor Beam (Ring Center z=-1.5 -> Giant Void Rift z=-82)
        var axialM = new Matrix4f(root).rotateX((float)(-PI / 2.0));
        SciFiMachineRenderer.additiveFinBeam(buffers, axialM, 1.5f, 80.5f, 1.65f, 4.2f, 0x7d30ff, ticks, -0.16, 0.03, 0.06f);
        SciFiMachineRenderer.additiveCylinder(buffers, axialM, 1.5f, 80.5f, 0.68f, 1.45f, 0x6af5ff, ticks, -0.24, -0.05, 16, 0.09f);

        // 5. Twin Counter-Rotating Double-Helix Siphon Streams flowing BACK from the Rift (z=-78) into the Ring Center (z=-2)
        int helixSegs = 36;
        for (int strand = 0; strand < 2; strand++) {
            int col = strand == 0 ? 0xb458ff : 0x58f2ff;
            Vec3 prev = null;
            for (int i = 0; i <= helixSegs; i++) {
                double f = i / (double)helixSegs; // 0 = near ring, 1 = at rift
                double z = -2.5 + f * (riftZ + 4.5);
                double hr = 2.4 + f * 7.8; // funneling inward as energy approaches the ring!
                double ang = f * 3.5 * 2.0 * PI + strand * PI + ticks * 0.09;
                Vec3 pt = new Vec3(cos(ang) * hr, sin(ang) * hr, z);
                if (prev != null) {
                    float w = (float)(0.26 + f * 0.28);
                    beamBetween(buffers, root, prev, pt, w, w, col, ticks, -0.20, 0.0);
                }
                prev = pt;
            }
        }
        // Animated pulsing energy containment hoops streaming from the Rift back into the Ring Center!
        for (int h = 0; h < 7; h++) {
            double progress = 1.0 - ((ticks * 0.012 + h / 7.0) % 1.0); // 1.0 -> 0.0 (Rift -> Ring)
            float hz = (float)(progress * (riftZ + 4.0) - 2.0);
            float hr = (float)(3.2 + progress * 9.5);
            int col = h % 2 == 0 ? 0x62f4ff : 0xa954ff;
            var hoopM = new Matrix4f(root).translate(0f, 0f, hz).rotateX((float)(PI / 2.0));
            SciFiMachineRenderer.additiveCylinder(buffers, hoopM, -0.28f, 0.56f, hr, hr, col, ticks, 0.15, 0.04, 28, 0.4f);
        }

        // 6. Colossal 3D Spinning Void Rift Monument suspended straight through the Ring at z = -82!
        var riftFrame = new Matrix4f(root).translate(0f, 0f, (float)riftZ).rotateX((float)(PI / 2.0));
        new SpaceGeometry(buffers.getBuffer(SpaceGeometry.solidLayer()),
                buffers.getBuffer(SpaceGeometry.glowLayer()), riftFrame, ticks).vortex(30.0);
        // Outer additive gravitational lensing halo & swirling plasma corona (Iris HDR bloom!)
        SciFiMachineRenderer.additiveCylinder(buffers, riftFrame, -1.6f, 3.2f, 22.0f, 26.5f, 0x6a24ff, ticks, 0.08, 0.03, 36, 0.3f);
        SciFiMachineRenderer.additiveCylinder(buffers, riftFrame, -0.9f, 1.8f, 27.5f, 32.5f, 0x44d8ff, ticks, -0.10, -0.025, 36, 0.25f);
        var tiltedHalo = new Matrix4f(riftFrame).rotateZ(0.28f).rotateX(0.22f);
        SciFiMachineRenderer.additiveCylinder(buffers, tiltedHalo, -0.6f, 1.2f, 18.0f, 21.5f, 0xc26eff, ticks, 0.14, -0.05, 32, 0.35f);
    }

    private static void beamBetween(MultiBufferSource buffers, Matrix4f base, Vec3 from, Vec3 to,
                                    float wStart, float wEnd, int rgbColor, double ticks, double scrollSpeed, double spinSpeed) {
        Vec3 delta = to.subtract(from);
        float len = (float)delta.length();
        if (len < 0.05f) return;
        org.joml.Vector3f dir = new org.joml.Vector3f((float)delta.x, (float)delta.y, (float)delta.z).normalize();
        org.joml.Quaternionf rot = new org.joml.Quaternionf().rotateTo(new org.joml.Vector3f(0, 1, 0), dir);
        var m = new Matrix4f(base).translate((float)from.x, (float)from.y, (float)from.z).rotate(rot);
        SciFiMachineRenderer.additiveFinBeam(buffers, m, 0f, len, wStart, wEnd, rgbColor, ticks, scrollSpeed, spinSpeed, 0.08f);
    }
}
