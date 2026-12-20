package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.vertex.*;
import dev.modmind.unbound_mega.orbit.*;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import static java.lang.Math.*;

public final class SurfaceRenderer implements BlockEntityRenderer<Station> {
    private record Fx(ClientLevel world, Vec3 pos, String action, long start) {}
    private static final ArrayDeque<Fx> effects = new ArrayDeque<>();

    public static void install(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Surface.type.get(), context -> new SurfaceRenderer());
            if (ModList.get().isLoaded("create")) dev.modmind.unbound_mega.compat.create.RotorRenderer.register(event);
        });
        NeoForge.EVENT_BUS.addListener(SurfaceRenderer::renderFx);
    }

    public static void effect(CompoundTag tag) {
        var world = Minecraft.getInstance().level;
        if (world == null) return;
        if (effects.size() >= 64) effects.removeFirst();
        effects.add(new Fx(world, Vec3.atBottomCenterOf(BlockPos.of(tag.getLong("pos"))), tag.getString("fx"), world.getGameTime()));
    }

    private static void renderFx(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ShaderPass.SHADOW.getAsBoolean()) return;
        var game = Minecraft.getInstance();
        effects.removeIf(fx -> fx.world != game.level || fx.world.getGameTime() - fx.start > (fx.action.equals("beam") ? 24 : 64));
        if (effects.isEmpty()) return;
        var pose = event.getPoseStack();
        var buffers = game.renderBuffers().bufferSource();
        var draw = new MachineRenderer.Draw(pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        for (var fx : effects) {
            double age = fx.world.getGameTime() - fx.start + event.getPartialTick().getGameTimeDeltaPartialTick(false);
            var offset = fx.pos.subtract(event.getCamera().getPosition());
            pose.pushPose();
            pose.translate(offset.x, offset.y, offset.z);
            var mat = new Matrix4f(pose.last().pose());
            switch (fx.action) {
                case "pod", "rocket" -> {
                    boolean launch = fx.action.equals("rocket");
                    double progress = Math.min(1, age / 58.0);
                    double height = launch ? progress * progress * 110.0 : (1.0 - progress * progress) * 110.0;
                    draw.part(launch ? "mass_launcher_capsule" : "drop_pod", height);
                    // Additive glowing rocket thruster exhaust & orbital guide laser!
                    float plumeY = (float)(launch ? Math.max(0.0, height - 6.5) : height + 0.8);
                    float plumeH = launch ? 7.2f : 5.5f;
                    SciFiMachineRenderer.additiveFinBeam(buffers, mat, plumeY, plumeH,
                            launch ? 0.85f : 0.65f, launch ? 0.32f : 0.95f,
                            launch ? 0xff8c1a : 0x38d4ff, age, 0.35, 0.12, 0.25f);
                    SciFiMachineRenderer.additiveFinBeam(buffers, mat, 0f, 120f,
                            0.22f, 0.22f, launch ? 0x3898ff : 0x24d8ff, age, launch ? -0.20 : 0.20, 0.04, 0.08f);
                    for (int trail = 0; trail < 3; trail++) {
                        fx.world.addParticle(trail % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.CAMPFIRE_COSY_SMOKE,
                                fx.pos.x + Math.random() - 0.5, fx.pos.y + height + (launch ? -0.5 : 1.0),
                                fx.pos.z + Math.random() - 0.5, 0, launch ? -0.28 : 0.22, 0);
                    }
                }
                case "warp" -> {
                    // Blazing cyan-violet additive quantum warp beam + rising phase compression rings!
                    double fade = Math.max(0.0, Math.sin(Math.min(1.0, age / 60.0) * PI));
                    int outerCol = ((int)(0x68 * fade) << 16) | ((int)(0x22 * fade) << 8) | (int)(0xff * fade);
                    int innerCol = ((int)(0x55 * fade) << 16) | ((int)(0xe8 * fade) << 8) | (int)(0xff * fade);
                    SciFiMachineRenderer.additiveFinBeam(buffers, mat, 0f, 160f, 1.55f, 1.85f, outerCol, age, -0.22, 0.08, 0.07f);
                    SciFiMachineRenderer.additiveFinBeam(buffers, mat, 0f, 160f, 0.65f, 0.78f, innerCol, age, -0.32, -0.10, 0.12f);
                    for (int k = 0; k < 4; k++) {
                        float ry = (float)(((age * 0.48 + k * 2.2) % 9.0));
                        SciFiMachineRenderer.additiveCylinder(buffers, mat, ry, 0.32f, 1.35f, 1.45f, innerCol, age, 0.25, k % 2 == 0 ? 0.12 : -0.12, 16, 1.2f);
                    }
                }
                case "strike" -> {
                    // Targeting warning laser locking down from orbit
                    SciFiMachineRenderer.additiveFinBeam(buffers, mat, 0f, 220f, 0.42f, 0.42f, 0xff4210, age, 0.30, 0.08, 0.09f);
                    float ringR = (float)(3.8 - (age % 20.0) * 0.16);
                    SciFiMachineRenderer.additiveCylinder(buffers, mat, 0.4f, 0.45f, ringR, ringR + 0.15f, 0xff9824, age, 0.2, 0.09, 20, 1.0f);
                }
                case "beam" -> {
                    float size = (float)Math.sin(Math.min(1.0, age / 24.0) * PI);
                    SciFiMachineRenderer.additiveFinBeam(buffers, mat, 0f, 240f, size * 5.2f, size * 5.2f, 0x1e90ff, age, 0.38, 0.06, 0.05f);
                    SciFiMachineRenderer.additiveFinBeam(buffers, mat, 0f, 240f, size * 2.8f, size * 2.8f, 0x62f4ff, age, 0.45, -0.09, 0.08f);
                    SciFiMachineRenderer.additiveCylinder(buffers, mat, 0f, 240f, size * 1.4f, size * 1.4f, 0xffe888, age, 0.50, 0.14, 18, 0.10f);
                }
            }
            pose.popPose();
        }
        buffers.endBatch();
        buffers.endBatch(SciFiMachineRenderer.laserBeamLayer());
        buffers.endBatch(SciFiMachineRenderer.laserCoreLayer());
    }

    @Override
    public AABB getRenderBoundingBox(Station station) {
        boolean large = station.kind == Surface.Kind.SHIELD_DOME_PYLON || station.kind == Surface.Kind.ANTIGRAV_PYLON;
        return new AABB(station.getBlockPos()).inflate(large ? 49 : 6);
    }

    @Override
    public boolean shouldRenderOffScreen(Station station) {
        return station.kind == Surface.Kind.SHIELD_DOME_PYLON || station.kind == Surface.Kind.ANTIGRAV_PYLON;
    }

    @Override
    public int getViewDistance() {
        return 160;
    }

    @Override
    public void render(Station station, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean active = station.getBlockState().getValue(BlockStateProperties.LIT);
        boolean fx = !ShaderPass.SHADOW.getAsBoolean();
        double time = station.getLevel().getGameTime() + (double)partial;
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        SciFiMachineRenderer.renderSurfaceStation(station.kind, pose, buffers, time, active, light, overlay, fx);
        if (fx && active && station.visible) {
            if (station.kind == Surface.Kind.SHIELD_DOME_PYLON) {
                dome(pose, buffers);
            } else if (station.kind == Surface.Kind.ANTIGRAV_PYLON) {
                antigravField(pose, buffers, time);
            }
        }
        pose.popPose();
    }

    /** Full 360-degree 3D geodesic hexagonal energy shield sphere (upper AND lower hemispheres + sealed polar caps, radius = 48). */
    private static void dome(PoseStack pose, MultiBufferSource buffers) {
        var vertices = buffers.getBuffer(RenderType.debugQuads());
        var matrix = pose.last().pose();
        for (int row = -9; row <= 9; row++) {
            double latitude = Math.abs(row) == 9 ? Math.copySign(1.438, row) : row * 0.156;
            int cells = Math.abs(row) == 9 ? 6 : Math.max(6, (int)(48 * Math.cos(latitude)));
            for (int cell = 0; cell < cells; cell++) {
                double angle = (cell + row * 0.5) * 2.0 * PI / cells;
                var center = new Vec3(Math.cos(angle) * Math.cos(latitude), Math.sin(latitude), Math.sin(angle) * Math.cos(latitude)).scale(48.0);
                var tangent = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
                var up = tangent.cross(center.normalize());
                for (int side = 0; side < 6; side++) {
                    double start = side * PI / 3.0, end = start + PI / 3.0;
                    var first = tangent.scale(Math.sin(start)).add(up.scale(Math.cos(start)));
                    var second = tangent.scale(Math.sin(end)).add(up.scale(Math.cos(end)));
                    for (int band = 0; band < 2; band++) {
                        int color = band == 0 ? 0x1040eaff : Math.floorMod(cell + row, 8) == 0 ? 0xa8ffb54e : 0x8054f9ff;
                        double inner = band == 0 ? 0 : 3.38, outer = band == 0 ? 3.38 : 3.45;
                        for (var point : new Vec3[]{first.scale(inner), first.scale(outer), second.scale(outer), second.scale(inner)}) {
                            var vertex = center.add(point).normalize().scale(48.0);
                            vertices.addVertex(matrix, (float)vertex.x, (float)vertex.y, (float)vertex.z).setColor(color);
                        }
                    }
                }
            }
        }
        // Seal both North (+Y) and South (-Y) poles with interlocking 6-fold geodesic keystone hex caps
        for (double poleSign : new double[]{1.0, -1.0}) {
            var center = new Vec3(0.0, poleSign * 48.0, 0.0);
            for (int side = 0; side < 6; side++) {
                double start = side * PI / 3.0, end = start + PI / 3.0;
                var first = new Vec3(Math.cos(start), 0.0, Math.sin(start));
                var second = new Vec3(Math.cos(end), 0.0, Math.sin(end));
                for (int band = 0; band < 2; band++) {
                    int color = band == 0 ? 0x1440eaff : 0xb8ffb54e;
                    double inner = band == 0 ? 0.0 : 4.56, outer = band == 0 ? 4.56 : 4.65;
                    for (var point : new Vec3[]{first.scale(inner), first.scale(outer), second.scale(outer), second.scale(inner)}) {
                        var vertex = center.add(point).normalize().scale(48.0);
                        vertices.addVertex(matrix, (float)vertex.x, (float)vertex.y, (float)vertex.z).setColor(color);
                    }
                }
            }
        }
    }

    /** Translucent glowing cyan holographic 48-block spherical field boundary for Anti-Gravity Construction Pylon. */
    private static void antigravField(PoseStack pose, MultiBufferSource buffers, double time) {
        var mat = pose.last().pose();
        float R = 48.0f;
        // 1. Bright glowing additive equator perimeter band + upper/lower latitude reference rings (Iris bloom-native!)
        SciFiMachineRenderer.additiveCylinder(buffers, mat, -0.35f, 0.70f, R, R, 0x22c8ff, time, 0.08, 0.008, 48, 0.4f);
        double[] lats = {-0.85, -0.45, 0.45, 0.85};
        for (double lat : lats) {
            float ry = (float)(Math.sin(lat) * R);
            float rr = (float)(Math.cos(lat) * R);
            SciFiMachineRenderer.additiveCylinder(buffers, mat, ry - 0.18f, 0.36f, rr, rr, 0x1076bb, time, 0.05, lat > 0 ? -0.006 : 0.006, 40, 0.35f);
        }
        // 2. Smoothly rising anti-gravity scan pulse ring sweeping from bottom to top of the 48-block sphere!
        double sweepLat = ((time * 0.012) % 2.0 - 1.0) * (PI * 0.45);
        float sy = (float)(Math.sin(sweepLat) * R);
        float sr = (float)(Math.cos(sweepLat) * R);
        SciFiMachineRenderer.additiveCylinder(buffers, mat, sy - 0.25f, 0.50f, sr, sr, 0x42ecff, time, 0.14, 0.015, 48, 0.5f);

        // 3. 12 Subtle Glowing Cyan Longitude Meridian Arcs spanning the full 48-block sphere
        var vc = buffers.getBuffer(SciFiMachineRenderer.laserBeamLayer());
        int meridians = 12;
        int segs = 24;
        float halfW = 0.24f;
        int arcCol = 0xff1478b8;
        float vScroll = (float)((time * 0.04) % 1.0);
        for (int m = 0; m < meridians; m++) {
            double lon = m * (2.0 * PI / meridians) + time * 0.0012;
            float cx = (float)Math.cos(lon), cz = (float)Math.sin(lon);
            float tx = -cz * halfW, tz = cx * halfW;
            for (int s = 0; s < segs; s++) {
                double p0 = -PI * 0.48 + (PI * 0.96) * s / segs;
                double p1 = -PI * 0.48 + (PI * 0.96) * (s + 1) / segs;
                float r0 = (float)(Math.cos(p0) * R), y0 = (float)(Math.sin(p0) * R);
                float r1 = (float)(Math.cos(p1) * R), y1 = (float)(Math.sin(p1) * R);
                float x0 = cx * r0, z0 = cz * r0;
                float x1 = cx * r1, z1 = cz * r1;
                float v0 = vScroll + s * 0.5f, v1 = vScroll + (s + 1) * 0.5f;
                // Outer & inner faces
                vc.addVertex(mat, x0 - tx, y0, z0 - tz).setColor(arcCol).setUv(0f, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(cx, 0, cz);
                vc.addVertex(mat, x1 - tx, y1, z1 - tz).setColor(arcCol).setUv(0f, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(cx, 0, cz);
                vc.addVertex(mat, x1 + tx, y1, z1 + tz).setColor(arcCol).setUv(1f, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(cx, 0, cz);
                vc.addVertex(mat, x0 + tx, y0, z0 + tz).setColor(arcCol).setUv(1f, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(cx, 0, cz);

                vc.addVertex(mat, x0 + tx, y0, z0 + tz).setColor(arcCol).setUv(1f, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(-cx, 0, -cz);
                vc.addVertex(mat, x1 + tx, y1, z1 + tz).setColor(arcCol).setUv(1f, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(-cx, 0, -cz);
                vc.addVertex(mat, x1 - tx, y1, z1 - tz).setColor(arcCol).setUv(0f, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(-cx, 0, -cz);
                vc.addVertex(mat, x0 - tx, y0, z0 - tz).setColor(arcCol).setUv(0f, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(-cx, 0, -cz);
            }
        }
    }
}
