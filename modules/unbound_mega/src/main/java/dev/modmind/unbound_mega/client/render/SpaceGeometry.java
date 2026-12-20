package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.modmind.unbound_mega.core.travel.Orbit;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static java.lang.Math.*;

/**
 * Project Utopia high-resolution 1024x1024 PBR-textured & dual-pass emissive 3D geometry renderer
 * for all 7 megastructure archetypes (including the Geodesic Gold Dyson Shell & Endgame Ringworld).
 */
final class SpaceGeometry {
    static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("unbound_mega", "textures/space/megastructure_atlas.png");
    static final ResourceLocation EMISSIVE = ResourceLocation.fromNamespaceAndPath("unbound_mega", "textures/space/megastructure_emissive.png");

    static RenderType solidLayer() { return RenderType.entityCutoutNoCull(ATLAS); }
    static RenderType glowLayer() { return RenderType.eyes(EMISSIVE); }

    // 4x4 tile indices in megastructure_atlas.png (each tile = 256x256 px)
    static final int T_ARMOR      = 0;
    static final int T_HULL       = 1;
    static final int T_TRUSS      = 2;
    static final int T_WINDOWS    = 3;
    static final int T_DYSON      = 4;
    static final int T_BRASS      = 5;
    static final int T_RADIATOR   = 6;
    static final int T_OBSIDIAN   = 7;
    static final int T_CABLES     = 8;
    static final int T_HAZARD     = 9;
    static final int T_PLASMA     = 10;
    static final int T_GLASS      = 11;
    static final int T_RINGWORLD  = 12;
    static final int T_SILVER     = 13;
    static final int T_LIGHTSTRIP = 14;
    static final int T_SAIL       = 15;

    private static final float TILE_STEP = 0.25f;
    private static final float UV_PAD = 0.0025f;

    private final VertexConsumer out;
    private final VertexConsumer glow;
    private final boolean textured;
    private final Matrix4f frame;
    private final double time;
    private final Vector3f sunDir = new Vector3f(0.45f, 0.72f, 0.52f).normalize();
    private boolean close;
    private java.util.List<Occluder> occluders;
    private float activeScale = 1.0f;
    private final Vector3f tmpPos = new Vector3f();

    record Occluder(float cx, float cy, float cz, double distSq, double radiusSq) {}

    void setOccluders(java.util.List<Occluder> list) {
        this.occluders = list;
    }

    static java.util.List<Occluder> buildOccluders(Matrix4f frame,
            java.util.List<dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.BodySphere> bodies, Vec3 eye) {
        if (bodies == null || bodies.isEmpty()) return java.util.List.of();
        var list = new java.util.ArrayList<Occluder>(bodies.size());
        var v = new Vector3f();
        for (var b : bodies) {
            var delta = b.center().subtract(eye);
            double distSq = delta.lengthSqr();
            if (distSq < 1e-4) continue;
            v.set((float)delta.x, (float)delta.y, (float)delta.z);
            frame.transformDirection(v);
            double r = b.radius() * 1.022;
            if (distSq <= r * r * 1.005) continue;
            list.add(new Occluder(v.x, v.y, v.z, distSq, r * r));
        }
        return list;
    }

    private boolean isOccludedPoint(float px, float py, float pz) {
        if (occluders == null || occluders.isEmpty()) return false;
        double lenSq = (double)px * px + (double)py * py + (double)pz * pz;
        if (lenSq < 1e-8) return false;
        double len = sqrt(lenSq);
        double invLen = 1.0 / len;
        double rx = px * invLen, ry = py * invLen, rz = pz * invLen;
        double trueDist = len / activeScale;
        for (int i = 0, n = occluders.size(); i < n; i++) {
            var occ = occluders.get(i);
            double proj = rx * occ.cx + ry * occ.cy + rz * occ.cz;
            if (proj <= 0.0) continue;
            double perpSq = occ.distSq - proj * proj;
            if (perpSq < occ.radiusSq) {
                double entry = proj - sqrt(occ.radiusSq - perpSq);
                if (entry > 0.0 && entry < trueDist) return true;
            }
        }
        return false;
    }

    /** Legacy / offline GeometryChecks constructor (POSITION_COLOR compatible). */
    SpaceGeometry(VertexConsumer out, Matrix4f frame, double time) {
        this.out = out;
        this.glow = null;
        this.textured = false;
        this.frame = frame;
        this.time = time;
    }

    /** High-res 1024x1024 textured dual-pass constructor (entityCutoutNoCull + eyes). */
    SpaceGeometry(VertexConsumer solid, VertexConsumer glow, Matrix4f frame, double time) {
        this.out = solid;
        this.glow = glow;
        this.textured = true;
        this.frame = frame;
        this.time = time;
    }

    // Color tints (brighter when textured so baked 256x256 PBR detail shines cleanly)
    private static final int WHITE     = 0xffffffff;
    private static final int COOL_TINT = 0xffdce8f4;
    private static final int DARK_TINT = 0xff9fb0c2;
    private static final int WARM_TINT = 0xfff5e4c6;
    private static final int GOLD      = 0xffffc442;
    private static final int BRASS     = 0xffdfb058;
    private static final int IVORY     = 0xfffff6cc;
    private static final int ICE       = 0xff62f0ff;
    private static final int MAGMA     = 0xffff601a;
    private static final int VIOLET    = 0xffb862ff;

    private static boolean hasEmissive(int tile) {
        return switch (tile) {
            case T_WINDOWS, T_DYSON, T_BRASS, T_RADIATOR, T_OBSIDIAN, T_HAZARD,
                 T_PLASMA, T_GLASS, T_RINGWORLD, T_LIGHTSTRIP, T_SAIL, T_CABLES -> true;
            default -> false;
        };
    }

    private static int shade(int color, Vector3f normal, Vector3f sunDir) {
        float d = normal.dot(sunDir);
        float light = max(0f, d);
        float rim = 1f - abs(d);
        float gain = 0.42f + 0.68f * light + 0.12f * rim * rim;
        int a = (color >>> 24) & 255;
        int r = min(255, (int)(((color >> 16) & 255) * gain + 6));
        int g = min(255, (int)(((color >> 8) & 255) * gain + 9));
        int b = min(255, (int)((color & 255) * gain + 14 - 8 * light));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static float u0(int tile) { return (tile & 3) * TILE_STEP + UV_PAD; }
    private static float v0(int tile) { return (tile >> 2) * TILE_STEP + UV_PAD; }
    private static float u1(int tile) { return ((tile & 3) + 1) * TILE_STEP - UV_PAD; }
    private static float v1(int tile) { return ((tile >> 2) + 1) * TILE_STEP - UV_PAD; }

    private void emitVert(VertexConsumer vc, Matrix4f m, float x, float y, float z,
                          int color, float u, float v, float nx, float ny, float nz) {
        if (textured) {
            vc.addVertex(m, x, y, z)
              .setColor(color)
              .setUv(u, v)
              .setOverlay(OverlayTexture.NO_OVERLAY)
              .setLight(LightTexture.FULL_BRIGHT)
              .setNormal(nx, ny, nz);
        } else {
            vc.addVertex(m, x, y, z).setColor(color);
        }
    }

    private void emitQuad(VertexConsumer vc, Matrix4f m, int color, int tile,
                          int a, int b, int c, int d, float nx, float ny, float nz) {
        if (occluders != null && !occluders.isEmpty()) {
            float ax = (a & 1) - 0.5f, ay = ((a >> 1) & 1) - 0.5f, az = ((a >> 2) & 1) - 0.5f;
            float bx = (b & 1) - 0.5f, by = ((b >> 1) & 1) - 0.5f, bz = ((b >> 2) & 1) - 0.5f;
            float cx = (c & 1) - 0.5f, cy = ((c >> 1) & 1) - 0.5f, cz = ((c >> 2) & 1) - 0.5f;
            float dx = (d & 1) - 0.5f, dy = ((d >> 1) & 1) - 0.5f, dz = ((d >> 2) & 1) - 0.5f;
            m.transformPosition((ax + bx + cx + dx) * 0.25f, (ay + by + cy + dy) * 0.25f, (az + bz + cz + dz) * 0.25f, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
            m.transformPosition(ax, ay, az, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
            m.transformPosition(bx, by, bz, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
            m.transformPosition(cx, cy, cz, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
            m.transformPosition(dx, dy, dz, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
        }
        float ua = u0(tile), va = v0(tile), ub = u1(tile), vb = v1(tile);
        emitVert(vc, m, (a & 1) - 0.5f, ((a >> 1) & 1) - 0.5f, ((a >> 2) & 1) - 0.5f, color, ua, vb, nx, ny, nz);
        emitVert(vc, m, (b & 1) - 0.5f, ((b >> 1) & 1) - 0.5f, ((b >> 2) & 1) - 0.5f, color, ua, va, nx, ny, nz);
        emitVert(vc, m, (c & 1) - 0.5f, ((c >> 1) & 1) - 0.5f, ((c >> 2) & 1) - 0.5f, color, ub, va, nx, ny, nz);
        emitVert(vc, m, (d & 1) - 0.5f, ((d >> 1) & 1) - 0.5f, ((d >> 2) & 1) - 0.5f, color, ub, vb, nx, ny, nz);
    }

    private void triQuad(Matrix4f m, Vector3f a, Vector3f b, Vector3f c, Vector3f n, int color, int tile, boolean emissive) {
        if (occluders != null && !occluders.isEmpty()) {
            float cx = (a.x + b.x + c.x) * (1f / 3f);
            float cy = (a.y + b.y + c.y) * (1f / 3f);
            float cz = (a.z + b.z + c.z) * (1f / 3f);
            m.transformPosition(cx, cy, cz, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
            m.transformPosition(a.x, a.y, a.z, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
            m.transformPosition(b.x, b.y, b.z, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
            m.transformPosition(c.x, c.y, c.z, tmpPos);
            if (isOccludedPoint(tmpPos.x, tmpPos.y, tmpPos.z)) return;
        }
        float ua = u0(tile), va = v0(tile), ub = u1(tile), vb = v1(tile);
        float um = (ua + ub) * 0.5f;
        emitVert(out, m, a.x, a.y, a.z, color, ua, vb, n.x, n.y, n.z);
        emitVert(out, m, b.x, b.y, b.z, color, ub, vb, n.x, n.y, n.z);
        emitVert(out, m, c.x, c.y, c.z, color, um, va, n.x, n.y, n.z);
        emitVert(out, m, c.x, c.y, c.z, color, um, va, n.x, n.y, n.z);
        if (emissive && glow != null) {
            emitVert(glow, m, a.x, a.y, a.z, WHITE, ua, vb, n.x, n.y, n.z);
            emitVert(glow, m, b.x, b.y, b.z, WHITE, ub, vb, n.x, n.y, n.z);
            emitVert(glow, m, c.x, c.y, c.z, WHITE, um, va, n.x, n.y, n.z);
            emitVert(glow, m, c.x, c.y, c.z, WHITE, um, va, n.x, n.y, n.z);
        }
    }

    /** Fullbright emissive box (plasma beams, light strips, strobes, solar sails). */
    private void glowBox(Matrix4f m, double x, double y, double z, int color, int tile) {
        var b = new Matrix4f(m).scale((float)x, (float)y, (float)z);
        int solidCol = (0xff << 24) | (color & 0xffffff);
        emitQuad(out, b, solidCol, tile, 0, 2, 3, 1, 0, 0, -1);
        emitQuad(out, b, solidCol, tile, 4, 5, 7, 6, 0, 0, 1);
        emitQuad(out, b, solidCol, tile, 0, 4, 6, 2, -1, 0, 0);
        emitQuad(out, b, solidCol, tile, 1, 3, 7, 5, 1, 0, 0);
        emitQuad(out, b, solidCol, tile, 0, 1, 5, 4, 0, -1, 0);
        emitQuad(out, b, solidCol, tile, 2, 6, 7, 3, 0, 1, 0);
        if (glow != null) {
            emitQuad(glow, b, color, tile, 0, 2, 3, 1, 0, 0, -1);
            emitQuad(glow, b, color, tile, 4, 5, 7, 6, 0, 0, 1);
            emitQuad(glow, b, color, tile, 0, 4, 6, 2, -1, 0, 0);
            emitQuad(glow, b, color, tile, 1, 3, 7, 5, 1, 0, 0);
            emitQuad(glow, b, color, tile, 0, 1, 5, 4, 0, -1, 0);
            emitQuad(glow, b, color, tile, 2, 6, 7, 3, 0, 1, 0);
        }
    }

    private void box(Matrix4f m, double x, double y, double z, int color) {
        glowBox(m, x, y, z, color, T_PLASMA);
    }

    /** Sun-shaded PBR textured box with automatic emissive second pass for lit tiles! */
    private void litBox(Matrix4f m, double x, double y, double z, int color, int tile) {
        var b = new Matrix4f(m).scale((float)x, (float)y, (float)z);
        var n = new Vector3f();
        boolean emit = glow != null && hasEmissive(tile);
        for (int axis = 0; axis < 3; axis++) {
            m.getColumn(axis, n).normalize();
            int lit = shade(color, n, sunDir);
            float lx = n.x, ly = n.y, lz = n.z;
            int back = shade(color, n.negate(), sunDir);
            float bx = n.x, by = n.y, bz = n.z;
            switch (axis) {
                case 0 -> {
                    emitQuad(out, b, back, tile, 0, 4, 6, 2, bx, by, bz);
                    emitQuad(out, b, lit,  tile, 1, 3, 7, 5, lx, ly, lz);
                    if (emit) {
                        emitQuad(glow, b, WHITE, tile, 0, 4, 6, 2, bx, by, bz);
                        emitQuad(glow, b, WHITE, tile, 1, 3, 7, 5, lx, ly, lz);
                    }
                }
                case 1 -> {
                    emitQuad(out, b, back, tile, 0, 1, 5, 4, bx, by, bz);
                    emitQuad(out, b, lit,  tile, 2, 6, 7, 3, lx, ly, lz);
                    if (emit) {
                        emitQuad(glow, b, WHITE, tile, 0, 1, 5, 4, bx, by, bz);
                        emitQuad(glow, b, WHITE, tile, 2, 6, 7, 3, lx, ly, lz);
                    }
                }
                case 2 -> {
                    emitQuad(out, b, back, tile, 0, 2, 3, 1, bx, by, bz);
                    emitQuad(out, b, lit,  tile, 4, 5, 7, 6, lx, ly, lz);
                    if (emit) {
                        emitQuad(glow, b, WHITE, tile, 0, 2, 3, 1, bx, by, bz);
                        emitQuad(glow, b, WHITE, tile, 4, 5, 7, 6, lx, ly, lz);
                    }
                }
            }
        }
    }

    private static Matrix4f at(Matrix4f m, double x, double y, double z) {
        return new Matrix4f(m).translate((float)x, (float)y, (float)z);
    }

    private static Matrix4f radial(Matrix4f base, double angle, double radius, double y) {
        return new Matrix4f(base).rotateY((float)angle).translate((float)radius, (float)y, 0);
    }

    private void beam(Matrix4f m, Vec3 end, double width, int color) {
        float length = (float)end.length();
        if (length < 0.001f) return;
        var axis = end.normalize().toVector3f();
        var rot = new Quaternionf().rotationTo(0, 1, 0, axis.x, axis.y, axis.z);
        int segs = (occluders != null && !occluders.isEmpty() && length > 24f)
                ? min(16, max(6, (int)(length / 18f))) : 1;
        double segLen = length / segs;
        for (int i = 0; i < segs; i++) {
            double f = (i + 0.5) / segs;
            glowBox(at(m, end.x * f, end.y * f, end.z * f).rotate(rot),
                    width, segLen * 1.02, width, color, T_PLASMA);
        }
    }

    private void strut(Matrix4f m, Vec3 from, Vec3 to, double width, int color, int tile) {
        Vec3 diff = to.subtract(from);
        float length = (float)diff.length();
        if (length < 0.001f) return;
        var axis = diff.normalize().toVector3f();
        litBox(at(m, (from.x + to.x) * 0.5, (from.y + to.y) * 0.5, (from.z + to.z) * 0.5)
                .rotate(new Quaternionf().rotationTo(0, 1, 0, axis.x, axis.y, axis.z)),
                width, length, width, color, tile);
    }

    private void navStrobe(Matrix4f m, int color) {
        double pulse = pow(max(0, cos(time * 0.18)), 12);
        double s = 1.2 + pulse * 1.4;
        glowBox(m, s, s, s, pulse > 0.78 ? WHITE : color, T_LIGHTSTRIP);
    }

    private void windowStrip(Matrix4f m, double length, double height, int color) {
        glowBox(m, 0.38, height, length * 0.92, color, T_LIGHTSTRIP);
    }

    private void hoop(Matrix4f m, double radius, double w, int color, int count, int nodes) {
        double step = 2 * PI / max(1, count);
        double span = 2 * radius * tan(step * 0.5) * 1.03;
        for (int i = 0; i < count; i++) {
            var cell = new Matrix4f(m).rotateY((float)(step * i)).translate((float)radius, 0, 0);
            glowBox(cell, w, w * 0.72, span, color, T_LIGHTSTRIP);
            if (nodes > 0 && i % nodes == 0) {
                litBox(cell, w * 1.9, w * 2.5, w * 2.1, COOL_TINT, T_SILVER);
                glowBox(cell, w * 2.15, w * 1.0, w * 2.35, color == GOLD ? IVORY : ICE, T_PLASMA);
            }
        }
    }

    /** Project Utopia multi-column checkerboard titanium spine with alpha-cutout steel X-truss & micro-windows! */
    private void utopiaSpine(Matrix4f m, double height, double halfW, int accent, int primaryTile, int altTile) {
        // Segmented open X-truss steel lattice core (real alpha cutout!)
        int trussSegs = max(4, (int)(height / (halfW * 2.2)));
        double tH = height / trussSegs;
        for (int t = 0; t < trussSegs; t++) {
            double y = -height * 0.5 + (t + 0.5) * tH;
            litBox(at(m, 0, y, 0), halfW * 1.25, tH * 0.99, halfW * 1.25, COOL_TINT, T_TRUSS);
        }
        double col = halfW * 0.62;
        int tiers = close ? max(8, (int)(height / 12)) : max(4, (int)(height / 24));
        double segH = height / tiers;
        for (int t = 0; t < tiers; t++) {
            double y = -height * 0.5 + (t + 0.5) * segH;
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    int hash = (t * 7 + sx * 3 + sz * 5) & 3;
                    int tile = hash == 0 ? T_WINDOWS : (hash == 1 ? altTile : primaryTile);
                    int tint = hash == 0 ? WHITE : (hash == 2 ? COOL_TINT : WHITE);
                    litBox(at(m, sx * halfW * 0.85, y, sz * halfW * 0.85), col, segH * 0.95, col, tint, tile);
                }
            }
            if (t % 2 == 0) {
                litBox(at(m, 0, y - segH * 0.48, 0), halfW * 2.6, 1.5, halfW * 2.6, COOL_TINT, T_SILVER);
                glowBox(at(m, 0, y - segH * 0.48, 0), halfW * 2.68, 0.44, halfW * 2.68, accent, T_LIGHTSTRIP);
            }
        }
        // Vertical braided carbon-nanotube antenna/tether extensions at both ends + strobes
        for (int s = -1; s <= 1; s += 2) {
            litBox(at(m, 0, s * (height * 0.5 + 16), 0), 3.6, 32, 3.6, WHITE, T_CABLES);
            litBox(at(m, 0, s * (height * 0.5 + 10), 0), halfW * 1.15, 20, halfW * 1.15, COOL_TINT, T_TRUSS);
            navStrobe(at(m, 0, s * (height * 0.5 + 33), 0), 0xffff2f2f);
        }
    }

    /** Project Utopia cantilevered radial transfer ring with dense micro-windows, truss ribs & guy-wires! */
    private void cantileverRing(Matrix4f base, double y, double radius, double width, double collarOffset,
                                int accent, int hullTile, int trimTile, boolean complete, boolean gantries) {
        int count = close ? 48 : 24;
        double step = 2 * PI / count;
        double span = 2 * radius * tan(step * 0.5);
        int visible = complete ? count : (count * 2 / 3);
        var deck = at(base, 0, y, 0);
        for (int i = 0; i < visible; i++) {
            var cell = radial(deck, i * step, radius, 0);
            int panelTile = (i % 3 == 0) ? T_WINDOWS : hullTile;
            litBox(cell, width, width * 0.72, span + 0.16, WHITE, panelTile);
            // Upper & lower brushed silver structural rim rails
            litBox(at(cell, 0, width * 0.48, 0), width * 0.88, 0.75, span + 0.12, COOL_TINT, T_SILVER);
            litBox(at(cell, 0, -width * 0.48, 0), width * 0.88, 0.75, span + 0.12, DARK_TINT, T_HULL);
            // Underside open steel truss apron
            if (close) {
                litBox(at(cell, 0, -width * 0.85, 0), width * 0.65, width * 0.65, span + 0.1, COOL_TINT, T_TRUSS);
            }
            windowStrip(at(cell, width * 0.53, 0, 0), span, width * 0.24, accent);
            if (i % (count / 8) == 0) {
                litBox(cell, width * 1.5, width * 1.4, width * 1.48, WHITE, trimTile);
                glowBox(at(cell, width * 0.78, 0, 0), 0.48, width * 0.52, width * 1.05, accent, T_LIGHTSTRIP);
                navStrobe(at(cell, width * 0.92, width * 0.8, 0), accent);
            }
        }
        // 8 radial truss spokes + protruding docking gantries + diagonal tension guy-wires!
        int spokes = 8;
        for (int i = 0; i < spokes; i++) {
            double a = i * 2 * PI / spokes;
            double ca = cos(a), sa = sin(a);
            var spoke = radial(deck, a, radius * 0.5, 0);
            litBox(spoke, radius, width * 0.46, width * 0.62, COOL_TINT, T_TRUSS);
            litBox(at(spoke, 0, width * 0.30, 0), radius, 0.65, width * 0.72, WHITE, T_HAZARD);
            glowBox(at(spoke, 0, 0, width * 0.33), radius * 0.86, 0.38, 0.28, accent, T_LIGHTSTRIP);
            if (collarOffset > 0) {
                Vec3 ringAnchor = new Vec3(ca * radius * 0.88, y, sa * radius * 0.88);
                Vec3 upperCollar = new Vec3(ca * 7.5, y + collarOffset, sa * 7.5);
                Vec3 lowerCollar = new Vec3(ca * 7.5, y - collarOffset, sa * 7.5);
                strut(base, ringAnchor, upperCollar, 0.55, COOL_TINT, T_SILVER);
                strut(base, ringAnchor, lowerCollar, 0.55, DARK_TINT, T_SILVER);
            }
            if (gantries && (i % 2 == 0 || close)) {
                var gantry = radial(deck, a, radius + width * 1.55, 0);
                litBox(gantry, width * 2.4, width * 0.42, width * 0.72, WHITE, T_HAZARD);
                glowBox(at(gantry, 0, width * 0.26, 0), width * 2.1, 0.32, 0.36, accent, T_LIGHTSTRIP);
                navStrobe(at(gantry, width * 1.25, width * 0.38, 0), i % 2 == 0 ? ICE : 0xffff3838);
            }
        }
    }

    private void shuttleTraffic(Matrix4f m, double radius, int count) {
        if (!close) return;
        for (int i = 0; i < count; i++) {
            double a = time * (0.011 + i * 0.0012) + i * 2.35;
            var ship = radial(m, a, radius * (0.85 + 0.24 * cos(2 * a)), 12 * sin(3 * a) + (i - count * 0.5) * 4);
            litBox(ship, 2.2, 1.3, 5.2, WHITE, T_ARMOR);
            litBox(ship, 5.0, 0.55, 1.6, COOL_TINT, T_SILVER);
            glowBox(at(ship, 0, 0, 3.0), 1.2, 0.65, 1.8, ICE, T_PLASMA);
            glowBox(at(ship, 0, 0.62, -1.2), 1.1, 0.4, 1.1, IVORY, T_LIGHTSTRIP);
        }
    }

    /** Phase 1 + Textured Upgrade: Frequency-2 Geodesic Gold Dyson Shell wrapping the Sun + DCP linkage! */
    private void geodesicDysonShell(Matrix4f sun, double ring, int stage, long sails, long nodes, Vec3 hubOffset) {
        var shellFrame = new Matrix4f(sun).rotateY((float)(time * 0.00045));
        double frameCoverage = stage <= 0 ? 0.0 : (stage == 1 ? 0.35 : (stage == 2 ? 0.72 : 1.0));
        double dcpProgress = min(1.0, (max(0L, sails) * 0.00025 + max(0L, nodes) * 0.004));
        double panelCoverage = stage >= 3 ? (0.38 + 0.62 * dcpProgress)
                : (stage == 2 ? (0.14 + 0.45 * dcpProgress) : (0.18 * dcpProgress));

        int edgeLimit = min(GeodesicShell.EDGES.length, (int)round(GeodesicShell.EDGES.length * frameCoverage));
        int faceLimit = min(GeodesicShell.FACES.length, (int)round(GeodesicShell.FACES.length * panelCoverage));
        double strutW = ring * 0.019;

        // 1. Geodesic megatruss edges (high-res ribbed Brass & Gold plasma conduit girders!)
        for (int i = 0; i < edgeLimit; i++) {
            int[] e = GeodesicShell.EDGES[i];
            Vector3f va = GeodesicShell.VERTICES[e[0]];
            Vector3f vb = GeodesicShell.VERTICES[e[1]];
            Vec3 a = new Vec3(va.x * ring, va.y * ring, va.z * ring);
            Vec3 b = new Vec3(vb.x * ring, vb.y * ring, vb.z * ring);
            strut(shellFrame, a, b, strutW, WHITE, T_BRASS);
        }

        // 2. Geodesic vertex hub nodes (armored collar junctions + glowing golden cores)
        int nodeLimit = min(GeodesicShell.VERTICES.length, max(6, (int)round(GeodesicShell.VERTICES.length * frameCoverage)));
        for (int i = 0; i < nodeLimit; i++) {
            Vector3f v = GeodesicShell.VERTICES[i];
            var node = at(shellFrame, v.x * ring, v.y * ring, v.z * ring);
            double ns = ring * 0.038;
            litBox(node, ns, ns, ns, WHITE, T_HULL);
            glowBox(node, ns * 0.72, ns * 0.72, ns * 0.72, (i % 4 == 0 || nodes > 0) ? IVORY : GOLD, T_PLASMA);
        }

        // 3. Textured dark-gold micro-photovoltaic collector panels with glowing circuit traces!
        float rOuter = (float)(ring * 0.996);
        float rInner = (float)(ring * 0.986);
        for (int i = 0; i < faceLimit; i++) {
            int[] f = GeodesicShell.FACES[i];
            Vector3f a = new Vector3f(GeodesicShell.VERTICES[f[0]]);
            Vector3f b = new Vector3f(GeodesicShell.VERTICES[f[1]]);
            Vector3f c = new Vector3f(GeodesicShell.VERTICES[f[2]]);
            Vector3f n = GeodesicShell.FACE_NORMALS[i];
            Vector3f center = new Vector3f(a).add(b).add(c).div(3f);
            Vector3f pa = new Vector3f(a).lerp(center, 0.165f).mul(rOuter);
            Vector3f pb = new Vector3f(b).lerp(center, 0.165f).mul(rOuter);
            Vector3f pc = new Vector3f(c).lerp(center, 0.165f).mul(rOuter);
            int outerColor = shade(WARM_TINT, n, sunDir);
            triQuad(shellFrame, pa, pb, pc, n, outerColor, T_DYSON, true);
            // Warm backlit inner solar-reflection face
            Vector3f ia = new Vector3f(a).lerp(center, 0.195f).mul(rInner);
            Vector3f ib = new Vector3f(b).lerp(center, 0.195f).mul(rInner);
            Vector3f ic = new Vector3f(c).lerp(center, 0.195f).mul(rInner);
            triQuad(shellFrame, ic, ib, ia, new Vector3f(n).negate(), 0xffffc85a, T_SAIL, false);
        }

        // 4. Colossal Equatorial Super-Conduit Ring (ribbed brass + micro-window control bays!)
        double eqRadius = ring * 1.19;
        var eq = new Matrix4f(sun).rotateY((float)(time * 0.0008)).rotateX(0.14f);
        int segs = 64;
        double step = 2 * PI / segs;
        double span = 2 * eqRadius * tan(step * 0.5) * 1.04;
        double rw = ring * 0.036;
        for (int i = 0; i < segs; i++) {
            var cell = radial(eq, i * step, eqRadius, 0);
            litBox(cell, rw, rw * 0.62, span, WHITE, (i % 3 == 0) ? T_WINDOWS : T_HULL);
            litBox(at(cell, 0, rw * 0.38, 0), rw * 0.52, rw * 0.22, span, WHITE, T_BRASS);
            if (i % 4 == 0) {
                litBox(cell, rw * 1.65, rw * 1.45, rw * 1.65, WHITE, T_BRASS);
                glowBox(cell, rw * 1.85, rw * 0.65, rw * 0.85, IVORY, T_PLASMA);
            }
        }

        // 5. Shimmering Solar Sail Foil Swarms (Textured Golden Sail Tile!)
        int baseSails = stage >= 3 ? 96 : (stage == 2 ? 40 : 0);
        int totalSails = max(baseSails, Orbit.swarm(sails, nodes));
        for (int i = 0; i < totalSails; i++) {
            double belt = (i % 3 == 0) ? 0.14 : ((i % 3 == 1) ? -0.32 : 0.48);
            double orbitR = eqRadius * (0.96 + 0.07 * ((i % 5) / 4.0));
            var sail = new Matrix4f(sun)
                    .rotateX((float)belt)
                    .rotateY((float)(time * (0.0022 + (i % 7) * 0.00025) + i * 2.399))
                    .translate((float)orbitR, (float)(sin(i * 19.0) * ring * 0.06), 0);
            glowBox(sail, ring * 0.007, ring * 0.025, ring * 0.036,
                    sin(time * 0.12 + i * 37) > 0.22 ? WHITE : WARM_TINT, T_SAIL);
        }

        // 6. Curved golden plasma power arc connecting the Dyson Shell straight into the Control Hub spire!
        if (stage > 0) {
            Vec3 fromSunToHub = hubOffset;
            double len = fromSunToHub.length();
            if (len > ring * 1.05) {
                Vec3 dir = fromSunToHub.normalize();
                Vec3 start = dir.scale(ring * 1.0);
                Vec3 end = fromSunToHub.add(0, 74, 0);
                Vec3 prev = start;
                for (int i = 1; i <= 24; i++) {
                    double f = i / 24.0;
                    double arch = sin(PI * f) * ring * 0.15;
                    Vec3 next = start.lerp(end, f).add(0, arch, 0);
                    beam(at(sun, prev.x, prev.y, prev.z), next.subtract(prev), 7.5, 0x88ffaa22);
                    beam(at(sun, prev.x, prev.y, prev.z), next.subtract(prev), 3.2, IVORY);
                    prev = next;
                }
            }
        }
    }

    /** Phase 5: Colossal Endgame Ringworld Halo wrapping the Sun + Shadow Square Ring! */
    private void spaceRingworld(Matrix4f sun, double haloRadius, int stage) {
        // Keep coplanar at y = 0 so the Ringworld passes dead-center through the Gateway Citadel at (haloRadius, 0, 0).
        var ringFrame = new Matrix4f(sun).rotateY((float)(time * 0.00022));
        int segs = 96;
        double step = 2 * PI / segs;
        double span = 2 * haloRadius * tan(step * 0.5) * 1.035;
        double bandH = haloRadius * 0.12;
        double thick = haloRadius * 0.024;
        int visible = stage >= 3 ? segs : (stage == 2 ? segs * 2 / 3 : segs / 3);
        for (int i = 0; i < visible; i++) {
            var cell = radial(ringFrame, i * step, haloRadius, 0);
            // Inner habitable Ringworld surface (continents + glowing conduits + cities!)
            litBox(cell, thick, bandH, span, WHITE, T_RINGWORLD);
            // Towering titanium rim walls on north & south edges
            litBox(at(cell, -thick * 1.15, bandH * 0.52, 0), thick * 2.5, bandH * 0.09, span, COOL_TINT, T_SILVER);
            litBox(at(cell, -thick * 1.15, -bandH * 0.52, 0), thick * 2.5, bandH * 0.09, span, COOL_TINT, T_SILVER);
            // Luminous cyan orbital navigation strips along rim crests
            glowBox(at(cell, -thick * 2.35, bandH * 0.52, 0), thick * 0.35, bandH * 0.025, span, ICE, T_LIGHTSTRIP);
            glowBox(at(cell, -thick * 2.35, -bandH * 0.52, 0), thick * 0.35, bandH * 0.025, span, ICE, T_LIGHTSTRIP);
            // Outer structural titanium keel ribs
            if (i % 3 == 0) {
                litBox(at(cell, thick * 1.15, 0, 0), thick * 1.5, bandH * 1.08, span * 0.36, COOL_TINT, T_TRUSS);
            }
        }
        // Inner ring of 16 orbiting rectangular Shadow Square plates cleanly outside the Dyson Sphere (2048 < 2432 < 3200)!
        double shadowR = haloRadius * 0.76;
        var shadowFrame = new Matrix4f(sun).rotateY((float)(time * 0.0010));
        for (int i = 0; i < 16; i++) {
            var plate = radial(shadowFrame, i * PI / 8.0, shadowR, 0);
            litBox(plate, thick * 0.55, bandH * 0.68, haloRadius * 0.13, DARK_TINT, T_HULL);
            glowBox(at(plate, 0, bandH * 0.36, 0), thick * 0.75, thick * 0.35, haloRadius * 0.13, GOLD, T_LIGHTSTRIP);
        }
    }

    void vortex(double radius) {
        var eye = new Matrix4f(frame).scale((float)radius);
        for (int i = 0; i < 12; i++) glowBox(new Matrix4f(eye).rotateY((float)(i * PI / 12)), 0.74, 0.09, 0.37, 0xff160d30, T_OBSIDIAN);
        for (int i = 0; i < 5; i++) {
            int sign = i % 2 == 0 ? 1 : -1;
            var rim = new Matrix4f(eye).rotateY((float)(time * 0.04 * sign + i * 1.6)).rotateX(0.08f * sign);
            hoop(rim, 0.4 + i * 0.14, 0.08 - i * 0.009, i % 2 == 0 ? VIOLET : ICE, 94 - i * 7, 0);
            for (int j = 0; j < 32; j++) {
                double r = 1.14 - j * 0.025;
                var mote = new Matrix4f(rim).rotateY(j * 0.112f).translate((float)r, j * 0.004f, 0);
                glowBox(mote, 0.025, 0.027, 0.052, j % 4 == 0 ? ICE : VIOLET, T_PLASMA);
            }
            Vec3 last = new Vec3(0.3, 0, 0);
            for (int j = 1; j <= 10; j++) {
                double noise = sin(floor(time * 0.48) * 41 + i * 21 + j * 12.45 + j * j);
                var next = new Vec3(0.3 + j * 0.076, noise * 0.055, noise * 0.13);
                beam(at(rim, last.x, last.y, last.z), next.subtract(last), 0.016, j % 3 == 0 ? IVORY : ICE);
                last = next;
            }
        }
    }

    void berth(Vec3 offset) {
        var base = at(frame, offset.x, offset.y - 1.8, offset.z);
        for (int side : new int[]{-1, 1}) {
            glowBox(at(base, side * 4.5, 0, 0), 0.24, 0.14, 9.5, ICE, T_LIGHTSTRIP);
            for (int i = -1; i <= 1; i++) {
                var light = at(base, side * 4.5, 0, i * 3.2);
                glowBox(light, 0.62, 0.28, 0.62, IVORY, T_LIGHTSTRIP);
                beam(light, new Vec3(-side * 2.2, 1.8, 0), 0.11, 0xb742bfff);
            }
        }
    }

    static float computeScale(CompoundTag tag, Vec3 camera, double far) {
        String type = tag.getString("type");
        var body = new Vec3(tag.getDouble("bodyX"), tag.getDouble("bodyY"), tag.getDouble("bodyZ"));
        var pos = new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
        var delta = pos.subtract(camera);
        boolean dyson = type.equals("dyson_ring");
        boolean ringworld = type.equals("ringworld");
        double ring = ringworld ? Math.max(tag.getDouble("radius"), tag.getDouble("bodyRadius") * 2.0) : tag.getDouble("bodyRadius") * 1.28;
        double reach = max(delta.length() + 180, body.distanceTo(camera) + ((dyson || ringworld) ? ring * 1.45 : 140));
        return (float)pow(1 + pow(reach / far, 6), -1.0 / 6);
    }

    /**
     * Emits an invisible celestial body sphere into a POSITION-only BufferBuilder
     * (drawn directly via GameRenderer::getPositionShader with colorMask=false, depthMask=true
     * so RenderType.setupRenderState NEVER resets colorMask back to true!).
     * Projects the body onto a safe mid-depth distance using the EXACT same angular silhouette
     * sin(asin(radius/dist)) = radius/dist as Unbound's SpaceSky.sphere, so it can NEVER be
     * clipped by zNear=0.05 even in ultra-low orbit and ALWAYS sits strictly in front of
     * more distant megastructures.
     */
    static void emitDepthSphere(VertexConsumer vc, Matrix4f frame, double safeDist, Vec3 bodyCenter, double radius, Vec3 camera) {
        var delta = bodyCenter.subtract(camera);
        double dist = delta.length();
        if (dist <= radius * 1.005 || safeDist <= 0.5) return;
        double sinTheta = Math.min(0.996, radius / dist);
        // Ensure sphere front surface stays safely beyond zNear (0.05) while matching exact angular radius.
        double centerD = Math.max(safeDist, 0.35 / Math.max(0.004, 1.0 - sinTheta));
        double projR = centerD * sinTheta;
        var dir = delta.scale(1.0 / dist);
        var m = new Matrix4f(frame)
                .translate((float)(dir.x * centerD), (float)(dir.y * centerD), (float)(dir.z * centerD))
                .scale((float)projR);
        int stacks = 20, slices = 36;
        for (int i = 0; i < stacks; i++) {
            double phi0 = -PI * 0.5 + PI * i / stacks;
            double phi1 = -PI * 0.5 + PI * (i + 1) / stacks;
            float y0 = (float)sin(phi0), r0 = (float)cos(phi0);
            float y1 = (float)sin(phi1), r1 = (float)cos(phi1);
            for (int j = 0; j < slices; j++) {
                double th0 = 2.0 * PI * j / slices;
                double th1 = 2.0 * PI * (j + 1) / slices;
                float c0 = (float)cos(th0), s0 = (float)sin(th0);
                float c1 = (float)cos(th1), s1 = (float)sin(th1);
                vc.addVertex(m, c0 * r0, y0, s0 * r0);
                vc.addVertex(m, c1 * r0, y0, s1 * r0);
                vc.addVertex(m, c1 * r1, y1, s1 * r1);
                vc.addVertex(m, c0 * r1, y1, s0 * r1);
            }
        }
    }

    static void flushDepthOnly(com.mojang.blaze3d.vertex.BufferBuilder builder) {
        var mesh = builder.build();
        if (mesh == null) return;
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionShader);
        com.mojang.blaze3d.systems.RenderSystem.colorMask(false, false, false, false);
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        try {
            com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.colorMask(true, true, true, true);
            com.mojang.blaze3d.systems.RenderSystem.enableCull();
        }
    }

    void station(CompoundTag tag, Vec3 camera, double far) {
        station(tag, camera, far, false);
    }

    void station(CompoundTag tag, Vec3 camera, double far, boolean skipSelfHull) {
        String type = tag.getString("type");
        int stage = tag.getInt("stage");
        var body = new Vec3(tag.getDouble("bodyX"), tag.getDouble("bodyY"), tag.getDouble("bodyZ"));
        var pos = new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
        var delta = pos.subtract(camera);
        var inward = body.subtract(pos);
        boolean dyson = type.equals("dyson_ring");
        boolean ringworld = type.equals("ringworld");
        if (skipSelfHull && !dyson && !ringworld) return;
        double ring = ringworld ? Math.max(tag.getDouble("radius"), tag.getDouble("bodyRadius") * 2.0) : tag.getDouble("bodyRadius") * 1.28;
        double reach = max(delta.length() + 180, body.distanceTo(camera) + ((dyson || ringworld) ? ring * 1.45 : 140));
        float scale = (float)pow(1 + pow(reach / far, 6), -1.0 / 6);
        this.activeScale = scale;
        var sky = new Matrix4f(frame).scale(scale);
        var dock = at(sky, delta.x, delta.y, delta.z);
        close = delta.length() < 1200;
        frame.transformDirection(pos.scale(-1).normalize().toVector3f(), sunDir).normalize();
        boolean done = tag.getBoolean("dockable");
        float spin = (float)(time * 0.008);
        var rotor = radial(dock, spin, 0, 0);
        var axis = inward.lengthSqr() > 1e-6 ? inward.normalize().toVector3f() : new Vector3f(0, -1, 0);
        var vertical = new Matrix4f(dock).rotate(new Quaternionf().rotationTo(0, -1, 0, axis.x, axis.y, axis.z));
        double gap = max(0, inward.length() - tag.getDouble("bodyRadius"));
        var surface = new Vec3(0, -gap, 0);

        if (ringworld) {
            var sun = at(dock, inward.x, inward.y, inward.z);
            spaceRingworld(sun, ring, stage);
            if (stage == 0 || skipSelfHull) return;
            // Ringworld Docking Citadel Gateway Spire
            utopiaSpine(dock, 144, 10.0, ICE, T_ARMOR, T_WINDOWS);
            cantileverRing(dock, 0, 74, 7.8, 48, ICE, T_ARMOR, T_SILVER, done, true);
            cantileverRing(dock, 32, 46, 5.2, 26, GOLD, T_WINDOWS, T_BRASS, stage >= 2, false);
            shuttleTraffic(dock, 106, stage * 4);

        } else if (dyson) {
            var sun = at(dock, inward.x, inward.y, inward.z);
            geodesicDysonShell(sun, ring, stage, tag.getLong("sails"), tag.getLong("nodes"), inward.scale(-1));
            if (stage == 0 || skipSelfHull) return;
            utopiaSpine(dock, 136, 9.5, GOLD, T_HULL, T_BRASS);
            cantileverRing(dock, 0, 68, 7.2, 46, GOLD, T_HULL, T_BRASS, done, true);
            cantileverRing(dock, 26, 44, 5.2, 26, IVORY, T_ARMOR, T_BRASS, stage >= 2, false);
            cantileverRing(dock, -28, 36, 4.6, 22, GOLD, T_HULL, T_BRASS, stage >= 2, false);
            var crown = at(dock, 0, 74, 0);
            glowBox(crown, 8, 8, 8, IVORY, T_PLASMA);
            glowBox(crown, 13, 13, 13, 0x77ffbc36, T_PLASMA);
            hoop(radial(dock, spin * 2, 0, 64), 16, 1.4, GOLD, 32, 4);
            shuttleTraffic(dock, 92, stage * 3);

        } else if (type.equals("stellar_forge")) {
            utopiaSpine(vertical, 128, 9.0, GOLD, T_HULL, T_BRASS);
            for (int i = 0; i < min(3, stage); i++) {
                double r = 56 + 18 * i;
                var cage = radial(vertical, (i % 2 == 0 ? 1 : -1) * spin * (1.2 - i * 0.2), 0, 0)
                        .rotateX(0.32f + i * 0.85f);
                cantileverRing(cage, 0, r, 5.5, 0, i == 0 ? IVORY : GOLD, T_HULL, T_BRASS, true, false);
                for (int j = 0; j < 6; j++) {
                    var injector = radial(cage, j * PI / 3, r, 0);
                    litBox(injector, 12, 24, 10, WHITE, T_BRASS);
                    glowBox(at(injector, -6.5, 0, 0), 1.6, 18, 4.5, IVORY, T_PLASMA);
                    navStrobe(at(injector, 0, 14, 0), GOLD);
                }
            }
            for (int i = 0; i < 8; i++) {
                double a = i * PI / 4;
                double h = 42 + stage * 11 + (i % 2) * 16;
                var crown = radial(vertical, a, 38, 28);
                litBox(crown, 7.5, h, 8.5, WHITE, i % 2 == 0 ? T_BRASS : T_ARMOR);
                strut(vertical, new Vec3(cos(a) * 38, 28 + h * 0.42, sin(a) * 38),
                        new Vec3(cos(a) * 9, 54, sin(a) * 9), 0.85, COOL_TINT, T_SILVER);
                glowBox(at(crown, 0, h * 0.48, 0), 3.0, 13, 3.0, GOLD, T_PLASMA);
                navStrobe(at(crown, 0, h * 0.5 + 8, 0), IVORY);
            }
            for (int i = 0; i < 6; i++) {
                glowBox(radial(rotor, i * 0.54, 0, 0).rotateX(i * 0.55f), 22, 23, 22, i % 2 == 0 ? IVORY : WHITE, T_PLASMA);
            }
            beam(vertical, surface, 30 + 4.5 * sin(time * 0.15), 0x66ff8308);
            beam(vertical, surface, 16, 0xdfffbe33);
            beam(vertical, surface, 6.5, 0xfffffff0);
            for (int i = 0; i < 14; i++) {
                double f = (i + time * 0.045) % 14 / 14.0;
                hoop(radial(vertical, spin + i, 0, -gap * f), 22 + f * 20, 2.2, IVORY, 32, 0);
            }
            shuttleTraffic(vertical, 108, stage * 3);

        } else if (type.equals("wormhole_tap")) {
            // Superconducting accelerator rings framing the Void Rift (no piercing needle!)
            var gate = new Matrix4f(dock).rotateX(0.85f);
            var sub = textured ? new SpaceGeometry(out, glow, gate, time) : new SpaceGeometry(out, gate, time);
            sub.occluders = this.occluders;
            sub.activeScale = this.activeScale;
            sub.vortex(done ? 78 : 42);
            for (int i = -1; i <= 1; i++) {
                double r = 82 - abs(i) * 14;
                var band = radial(gate, i == 0 ? spin : -spin, 0, i * 24).rotateZ(i * 0.18f);
                cantileverRing(band, 0, r, 5.4, 34, i == 0 ? VIOLET : ICE, T_OBSIDIAN, T_SILVER, done || i == 0, i == 0);
                for (int k = 0; k < 8; k++) {
                    var crystal = radial(band, k * PI / 4, r + 6, 6 * sin(time * 0.045 + k));
                    litBox(crystal, 8.5, 24, 8.5, WHITE, T_OBSIDIAN);
                    glowBox(at(crystal, 0, 14, 0).rotateX(0.78f).rotateZ(0.78f), 7, 7, 7, VIOLET, T_PLASMA);
                    glowBox(at(crystal, 0, -14, 0).rotateX(0.78f).rotateZ(0.78f), 5, 5, 5, ICE, T_PLASMA);
                    beam(crystal, new Vec3(-22, 5 * sin(k + time * 0.2), 0), 1.1, ICE);
                }
            }

        } else if (type.equals("mantle_drill")) {
            utopiaSpine(vertical, 134, 9.5, MAGMA, T_HULL, T_ARMOR);
            for (int i = 0; i < 6; i++) {
                double a = i * PI / 3;
                var fin = radial(vertical, a, 21, 18);
                litBox(fin, 24, 48, 3.6, WHITE, T_RADIATOR);
                for (int j = -3; j <= 3; j++) litBox(at(fin, 0, j * 7, 0), 27, 1.5, 4.4, WHITE, T_BRASS);
                strut(vertical, new Vec3(cos(a) * 34, -22, sin(a) * 34), new Vec3(cos(a) * 10, 32, sin(a) * 10), 1.3, COOL_TINT, T_SILVER);
                strut(vertical, new Vec3(cos(a) * 44, -42, sin(a) * 44), new Vec3(cos(a) * 14, -8, sin(a) * 14), 2.6, WHITE, T_TRUSS);
            }
            for (int sign = -1; sign <= 1; sign += 2) {
                var ringPlane = radial(vertical, sign * spin, 0, sign * 14).rotateX(sign * 0.12f);
                cantileverRing(ringPlane, 0, 46, 5.2, 24, MAGMA, T_HULL, T_BRASS, done, false);
            }
            if (done) {
                beam(vertical, surface, 12 + 2 * sin(time * 0.14), 0x99ff3211);
                beam(vertical, surface, 5.2, MAGMA);
                beam(vertical, surface, 1.8, IVORY);
                for (int i = 0; i < 8; i++) {
                    double f = (i + time * 0.05) % 8 / 8.0;
                    hoop(at(vertical, 0, -24 - gap * f * 0.6, 0), 18 - f * 8, 1.3, MAGMA, 32, 0);
                }
            }

        } else if (type.equals("orbital_harvester")) {
            utopiaSpine(vertical, 122, 8.5, GOLD, T_ARMOR, T_HULL);
            cantileverRing(vertical, 18, 62, 6.2, 34, GOLD, T_ARMOR, T_BRASS, done, true);
            cantileverRing(vertical, -18, 54, 5.6, 30, ICE, T_HULL, T_SILVER, done, false);
            for (int i = 0; i < 4; i++) {
                double a = i * PI / 2 + PI / 4;
                var pod = radial(vertical, a, 62, 0);
                litBox(pod, 18, 34, 18, WHITE, T_ARMOR);
                litBox(at(pod, 0, 0, 0), 20, 6, 20, WHITE, T_HAZARD);
                for (int j = -2; j <= 2; j++) litBox(at(pod, 11, j * 5.2, 0), 9, 1.8, 19, WHITE, T_TRUSS);
                litBox(at(pod, 9.4, 10, 0), 0.6, 9, 15, WHITE, T_WINDOWS);
                navStrobe(at(pod, 0, 19, 0), GOLD);
            }
            if (done) {
                beam(vertical, surface, 9 + 1.5 * sin(time * 0.2), 0x775beeff);
                beam(vertical, surface, 3.6, ICE);
                beam(vertical, surface, 1.3, WHITE);
            }
            shuttleTraffic(vertical, 88, stage * 3);

        } else {
            // Blueprint #1: Project Utopia Near-Earth / Planetary Orbital Space City Spire!
            utopiaSpine(dock, 164, 10.5, ICE, T_ARMOR, T_HULL);
            cantileverRing(dock, 6, 72, 7.6, 52, ICE, T_ARMOR, T_SILVER, done, true);
            cantileverRing(radial(dock, spin * 0.7, 0, 0), 34, 48, 5.4, 28, IVORY, T_WINDOWS, T_SILVER, stage >= 2, false);
            cantileverRing(dock, -30, 42, 5.0, 26, ICE, T_HULL, T_SILVER, stage >= 2, false);
            double cabinY = -48 + 26 * sin(time * 0.025);
            litBox(at(dock, 0, cabinY, 12.5), 7.5, 11, 7.5, WHITE, T_ARMOR);
            litBox(at(dock, 0, cabinY, 16.4), 5.6, 4.2, 0.5, WHITE, T_GLASS);
            shuttleTraffic(dock, 102, stage * 4);
        }
    }
}
