package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.platform.InputConstants;
import dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.realm.RingworldZones;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import dev.modmind.unbound_mega.compat.unbound.UnboundTransitOverlay;
import dev.modmind.unbound_mega.machine.Machines;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.Tag;
import dev.modmind.unbound_mega.compat.unbound.UnboundSpaceHud;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "unbound_mega", value = Dist.CLIENT)
public final class OrbitalClient {
    private static final OrbitalSkyEffects SKY = new OrbitalSkyEffects();
    private static final RingworldSkyEffects RINGWORLD_SKY = new RingworldSkyEffects();
    private static final KeyMapping DOCK = new KeyMapping("key.unbound_mega.dock", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K, "key.categories.gameplay");

    @EventBusSubscriber(modid = "unbound_mega", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) {
            MachineRenderer.PARTS.values().forEach(event::register);
        }
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) { event.register(DOCK); }
        @SubscribeEvent public static void sky(RegisterDimensionSpecialEffectsEvent event) {
            event.register(OrbitalZones.DIMENSION.location(), SKY);
            event.register(RingworldZones.DIMENSION.location(), RINGWORLD_SKY);
        }
        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(Machines.TYPE.get(), context -> new MachineRenderer());
            event.registerEntityRenderer(Machines.CABIN.get(),ElevatorCabinEntityRenderer::new);
            dev.modmind.unbound_mega.machine.CosmosNetwork.shuttle=ShuttleFlightManager::receive;
        }
        @SubscribeEvent public static void clientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
            if (net.neoforged.fml.ModList.get().isLoaded("distanthorizons")) {
                event.enqueueWork(() -> {
                    try {
                        dev.modmind.unbound_mega.compat.dh.DhRenderGuard.install();
                    } catch (Throwable ignored) {}
                });
            }
        }
    }

    @SubscribeEvent public static void hideRider(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre event) {
        if (event.getEntity().getVehicle() instanceof dev.modmind.unbound_mega.machine.ElevatorCabinEntity) event.setCanceled(true);
    }

    @SubscribeEvent public static void elevatorZoom(CalculateDetachedCameraDistanceEvent event) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof dev.modmind.unbound_mega.machine.ElevatorCabinEntity) {
            event.setDistance(20.0f);
        }
    }

    private static boolean matches(Minecraft game) {
        return game.level != null && game.level.dimension().location().toString().equals(TravelNetwork.view.getString("world"));
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        camera(Minecraft.getInstance(),false);
        dev.modmind.unbound_mega.compat.dh.VoxyRenderGuard.restore();
        ShuttleFlightManager.clear();
        MachineSoundController.clear();
        UnboundSpaceHud.clear();
        burst=-100;
        TravelNetwork.view = new net.minecraft.nbt.CompoundTag();
        TravelNetwork.transit = TravelNetwork.Transit.NONE;
    }

    private static net.minecraft.client.CameraType saved;
    private static void camera(Minecraft game, boolean riding) {
        if (riding) {
            if (saved==null) saved=game.options.getCameraType();
            if (game.options.getCameraType()!=net.minecraft.client.CameraType.THIRD_PERSON_BACK)
                game.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        } else if (saved!=null) {
            game.options.setCameraType(saved);
            saved=null;
        }
    }

    static long burst=-100;
    @SubscribeEvent public static void transition(RenderGuiEvent.Post event) {
        var level=Minecraft.getInstance().level;
        if (level!=null && level.dimension()==OrbitalZones.DIMENSION) {
            double age=level.getGameTime()-burst-6+event.getPartialTick().getGameTimeDeltaPartialTick(false);
            var screen=event.getGuiGraphics();
            if (age>=0 && age<25) screen.fill(0,0,screen.guiWidth(),screen.guiHeight(),(int)(137*Math.pow(1-age/25,2))<<24|0xfff4ce);
        }
        var route=TravelNetwork.transit;
        if(level!=null && route.direction()!=0) UnboundTransitOverlay.draw(event.getGuiGraphics(),route,
                level.getGameTime()-route.start()+event.getPartialTick().getGameTimeDeltaPartialTick(false));
    }

    public static String dockKey() { return DOCK.getTranslatedKeyMessage().getString(); }

    @SubscribeEvent public static void key(ClientTickEvent.Post event) {
        var game = Minecraft.getInstance();
        dev.modmind.unbound_mega.compat.dh.VoxyRenderGuard.tick(game);
        dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.notifyIfUnsupportedShader(game.level);
        camera(game,game.player!=null && game.player.getVehicle() instanceof dev.modmind.unbound_mega.machine.ElevatorCabinEntity);
        MachineSoundController.tick(game);
        while (DOCK.consumeClick()) {
            if (game.screen == null && matches(game) && TravelNetwork.view.contains("target")) {
                PacketDistributor.sendToServer(new TravelNetwork.Dock(ResourceLocation.parse(TravelNetwork.view.getString("target"))));
            }
        }
    }

    @SubscribeEvent public static void hud(RenderGuiEvent.Post event) {
        var game = Minecraft.getInstance();
        if(!matches(game) || game.options.hideGui || game.screen!=null) return;
        var view=TravelNetwork.view;
        boolean inSpace = dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.isSpace(game.level.dimension());
        if(!view.contains("target") && (!inSpace || view.getList("rings",Tag.TAG_COMPOUND).isEmpty())) return;
        var route=TravelNetwork.transit;
        if(UnboundTransitOverlay.opacity(route.direction(),game.level.getGameTime()-route.start())>0) return;
        UnboundSpaceHud.draw(event.getGuiGraphics(),view,DOCK.getTranslatedKeyMessage().getString(),
                game.level.dimension()==OrbitalZones.DIMENSION);
    }

    @SubscribeEvent public static void fog(net.neoforged.neoforge.client.event.ViewportEvent.RenderFog event) {
        var dim = event.getCamera().getEntity().level().dimension();
        if (dim == OrbitalZones.DIMENSION) {
            event.setNearPlaneDistance(10000f);
            event.setFarPlaneDistance(20000f);
            event.setCanceled(true);
        } else if (dim == RingworldZones.DIMENSION) {
            event.setNearPlaneDistance(10000f);
            event.setFarPlaneDistance(20000f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void fogColor(net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor event) {
        var dim = event.getCamera().getEntity().level().dimension();
        if (dim == OrbitalZones.DIMENSION || dim == RingworldZones.DIMENSION) {
            event.setRed(0f);
            event.setGreen(0f);
            event.setBlue(0f);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGH)
    public static void orbit(RenderLevelStageEvent event) {
        var level = Minecraft.getInstance().level;
        if (level == null || ShaderPass.SHADOW.getAsBoolean()) return;
        boolean pack = ShaderPass.PACK.getAsBoolean()
                && !dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.isPlainPipeline(level);
        if (event.getStage() != (pack ? RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS : RenderLevelStageEvent.Stage.AFTER_SKY)) return;
        var dimension = level.dimension();
        if (dimension == RingworldZones.DIMENSION) {
            RINGWORLD_SKY.draw(level, event.getPartialTick().getGameTimeDeltaPartialTick(false), event.getModelViewMatrix(), pack);
            return;
        }
        if (dimension != OrbitalZones.DIMENSION && !(TravelNetwork.view.getBoolean("rift")
                && dimension.location().toString().equals(TravelNetwork.view.getString("world"))
                && (dimension == net.minecraft.world.level.Level.END || dimension == net.minecraft.world.level.Level.OVERWORLD
                && level.getSkyDarken(1) < .48f || UnboundAdapterImpl.inDomain(dimension,false)))) return;
        if(dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.space(level)!=null) return;
        SKY.draw(level,event.getPartialTick().getGameTimeDeltaPartialTick(false),event.getModelViewMatrix(),pack);
    }

    @SubscribeEvent public static void windowSpace(RenderLevelStageEvent event) {
        var game = Minecraft.getInstance();
        if (game.level == null || ShaderPass.SHADOW.getAsBoolean()) return;
        boolean activeShader = ShaderPass.PACK.getAsBoolean()
                && !dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.isPlainPipeline(game.level);
        if (event.getStage() != (activeShader ? RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS : RenderLevelStageEvent.Stage.AFTER_SKY)) return;
        if (!matches(game) || !TravelNetwork.view.contains("rings")) return;
        // True space dimensions render megastructures in beacons() directly at camera coordinates.
        if (dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.isSpace(game.level.dimension())) return;
        var spaceKey = dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.activeSpace(game.level);
        if (spaceKey == null) return;
        var eye = dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.eyePosition();
        if (eye == null) return;
        var rings = TravelNetwork.view.getList("rings", Tag.TAG_COMPOUND);
        if (rings.isEmpty()) return;
        String currentSpace = spaceKey.location().toString();
        String selfId = TravelNetwork.view.getString("currentId");
        var buffers = game.renderBuffers().bufferSource();
        double ticks = game.level.getGameTime() + (double)event.getPartialTick().getGameTimeDeltaPartialTick(false);
        // RenderSystem.getModelViewMatrix() ALREADY holds the camera view matrix during BOTH AFTER_SKY and AFTER_CUTOUT_BLOCKS!
        // Always start from identity poseStack so camera rotation is NEVER applied twice!
        var frame = dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.orientFrame(
                new org.joml.Matrix4f(event.getPoseStack().last().pose()));
        double far = Math.min(game.gameRenderer.getDepthFar() * 0.42, Math.max(72.0, game.options.getEffectiveRenderDistance() * 11.0));
        boolean inRingworld = game.level.dimension() == RingworldZones.DIMENSION;

        // Collect & sort visible rings far-to-near so distant megastructures draw behind closer ones cleanly.
        var visibleRings = new java.util.ArrayList<net.minecraft.nbt.CompoundTag>();
        for (int index = 0; index < rings.size(); index++) {
            var ring = rings.getCompound(index);
            if (!currentSpace.equals(ring.getString("spaceDim"))) continue;
            String ringType = ring.getString("type");
            if (inRingworld && ringType.equals("ringworld")) continue;
            boolean isSelf = !selfId.isEmpty() && selfId.equals(ring.getString("id"));
            if (isSelf && !ringType.equals("dyson_ring") && !ringType.equals("ringworld")) continue;
            visibleRings.add(ring);
        }
        if (visibleRings.isEmpty()) return;
        visibleRings.sort((a, b) -> {
            double da = new net.minecraft.world.phys.Vec3(a.getDouble("x"), a.getDouble("y"), a.getDouble("z")).distanceToSqr(eye);
            double db = new net.minecraft.world.phys.Vec3(b.getDouble("x"), b.getDouble("y"), b.getDouble("z")).distanceToSqr(eye);
            return Double.compare(db, da);
        });

        var bodies = dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.bodies(spaceKey);
        double[] prevRange = new double[2];
        org.lwjgl.opengl.GL11.glGetDoublev(org.lwjgl.opengl.GL11.GL_DEPTH_RANGE, prevRange);
        boolean prevMask = org.lwjgl.opengl.GL11.glGetBoolean(org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK);
        try {
            if (activeShader) {
                org.lwjgl.opengl.GL11.glDepthRange(0.99996, 0.999992);
                com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
                var solid = buffers.getBuffer(SpaceGeometry.solidLayer());
                var glow = buffers.getBuffer(SpaceGeometry.glowLayer());
                var geometry = new SpaceGeometry(solid, glow, frame, ticks);
                // Exact analytic 3D ray-sphere occlusion against Earth, planets, and Sun:
                // prevents distant Dyson Sphere & far-side stations from ever drawing over Earth
                // without touching depthtex0 (100% shader/TAA/DLSS safe!).
                geometry.setOccluders(SpaceGeometry.buildOccluders(frame, bodies, eye));
                for (var ring : visibleRings) {
                    boolean isSelf = !selfId.isEmpty() && selfId.equals(ring.getString("id"));
                    geometry.station(ring, eye, far, isSelf);
                }
                buffers.endBatch(SpaceGeometry.solidLayer());
                buffers.endBatch(SpaceGeometry.glowLayer());
            } else {
                // AFTER_SKY pass: render each megastructure far-to-near with exact pixel-accurate invisible planet depth occluders!
                com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
                com.mojang.blaze3d.systems.RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
                for (var ring : visibleRings) {
                    boolean isSelf = !selfId.isEmpty() && selfId.equals(ring.getString("id"));
                    float scale = SpaceGeometry.computeScale(ring, eye, far);
                    String ringType = ring.getString("type");
                    var ringPos = new net.minecraft.world.phys.Vec3(ring.getDouble("x"), ring.getDouble("y"), ring.getDouble("z"));
                    var bodyPos = new net.minecraft.world.phys.Vec3(ring.getDouble("bodyX"), ring.getDouble("bodyY"), ring.getDouble("bodyZ"));
                    double ringDist = ringPos.distanceTo(eye);
                    double bodyDist = bodyPos.distanceTo(eye);
                    boolean aroundStar = ringType.equals("dyson_ring") || ringType.equals("ringworld");
                    double effectiveRingDist = aroundStar ? bodyDist : ringDist;
                    double ringFrontScaled = Math.max(2.0, (effectiveRingDist - (aroundStar ? ring.getDouble("bodyRadius") * 1.65 : 180.0)) * scale);

                    // 1. Clean depth buffer for this scaled layer
                    com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
                    com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);

                    // 2. Write TRUE depth-only spheres (BufferUploader + POSITION shader with colorMask=false so zero grey pixels EVER draw!)
                    var occBuf = com.mojang.blaze3d.vertex.Tesselator.getInstance()
                            .begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION);
                    boolean wroteOcc = false;
                    for (var b : bodies) {
                        double bDist = b.center().distanceTo(eye);
                        // Occlude whenever this celestial body is closer than the megastructure (or is the host star inside Dyson/Forge).
                        boolean isCloser = bDist + b.radius() * 0.5 < effectiveRingDist;
                        boolean isStarCore = aroundStar && b.center().distanceTo(bodyPos) < 40.0;
                        if (isCloser) {
                            double occDist = Math.min(18.0, ringFrontScaled * 0.45);
                            SpaceGeometry.emitDepthSphere(occBuf, frame, occDist, b.center(), b.radius() * 0.992, eye);
                            wroteOcc = true;
                        } else if (isStarCore && bDist > b.radius() * 1.05) {
                            // Keep star core at its true scaled depth so front Dyson shell panels stay in front of the Sun
                            // while back panels are cleanly occluded behind the Sun!
                            SpaceGeometry.emitDepthSphere(occBuf, frame, bDist * scale, b.center(), b.radius() * 0.98, eye);
                            wroteOcc = true;
                        }
                    }
                    if (wroteOcc) {
                        SpaceGeometry.flushDepthOnly(occBuf);
                    } else {
                        var unused = occBuf.build();
                        if (unused != null) unused.close();
                    }

                    // 3. Draw this megastructure cleanly occluded by any closer planet/star!
                    var solid = buffers.getBuffer(SpaceGeometry.solidLayer());
                    var glow = buffers.getBuffer(SpaceGeometry.glowLayer());
                    var geometry = new SpaceGeometry(solid, glow, frame, ticks);
                    geometry.station(ring, eye, far, isSelf);
                    buffers.endBatch(SpaceGeometry.solidLayer());
                    buffers.endBatch(SpaceGeometry.glowLayer());
                }
                // Reset depth to 1.0 BEFORE terrain/blocks so stations & Space Elevator ALWAYS render in front!
                com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
                com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            }
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.colorMask(true, true, true, true);
            com.mojang.blaze3d.systems.RenderSystem.depthMask(prevMask);
            org.lwjgl.opengl.GL11.glDepthRange(prevRange[0], prevRange[1]);
        }
    }

    @SubscribeEvent public static void beacons(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || ShaderPass.SHADOW.getAsBoolean()) return;
        var game = Minecraft.getInstance();
        if (!matches(game)) return;
        if (game.level != null && game.level.dimension() == OrbitalZones.DIMENSION) {
            int slot = TravelNetwork.view.getInt("slot");
            String machineType = TravelNetwork.view.getString("machine");
            var origin = OrbitalZones.origin(slot);
            var layout = dev.modmind.unbound_mega.core.realm.StationLayout.forType(machineType);
            var cam = event.getCamera().getPosition();
            var pose = event.getPoseStack();
            var buffers = game.renderBuffers().bufferSource();
            double ticks = game.level.getGameTime() + (double)event.getPartialTick().getGameTimeDeltaPartialTick(false);
            boolean drewSpectacle = false;

            if (layout.hasDrillShaft()) {
                double dx = origin.getX() + 0.5 - cam.x;
                double dy = origin.getY() + layout.drillTopOffsetY() - cam.y;
                double dz = origin.getZ() + 0.5 - cam.z;
                if (dx * dx + dz * dz < 320.0 * 320.0) {
                    pose.pushPose();
                    pose.translate(dx, dy, dz);
                    SurfaceMegaRenderer.orbitalDrillColumn(pose, buffers, ticks, layout.mantleDrill(), true);
                    pose.popPose();
                    drewSpectacle = true;
                }
            }

            if (layout.hasWormholeRing()) {
                var rc = layout.ringCenterPos(origin);
                double dx = rc.getX() + 0.5 - cam.x;
                double dy = rc.getY() + 0.5 - cam.y;
                double dz = rc.getZ() + 0.5 - cam.z;
                if (dx * dx + dz * dz < 380.0 * 380.0) {
                    pose.pushPose();
                    pose.translate(dx, dy, dz);
                    SurfaceMegaRenderer.wormholeRingSpectacle(pose, buffers, ticks, layout.ringInnerRadius(), true);
                    pose.popPose();
                    drewSpectacle = true;
                }
            }

            if (drewSpectacle) {
                buffers.endBatch(SpaceGeometry.solidLayer());
                buffers.endBatch(SpaceGeometry.glowLayer());
                buffers.endBatch(SciFiMachineRenderer.laserBeamLayer());
                buffers.endBatch(SciFiMachineRenderer.laserCoreLayer());
            }

            if (TravelNetwork.view.contains("form")) {
                var form = ResourceLocation.tryParse(TravelNetwork.view.getString("form"));
                if (form != null) {
                    var stack = UnboundAdapterImpl.shipDisplay(form);
                    if (!stack.isEmpty()) {
                        var port = layout.berthPos(origin).getCenter().add(0, 1.5, 0);
                        var offset = port.subtract(cam);
                        if (offset.lengthSqr() <= 160 * 160) {
                            pose.pushPose();
                            pose.translate(offset.x, offset.y, offset.z);
                            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
                            pose.scale(10, 10, 10);
                            game.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                                    OverlayTexture.NO_OVERLAY, pose, buffers, game.level, 0);
                            pose.popPose();
                            buffers.endBatch();
                            var pad = new SpaceGeometry(buffers.getBuffer(SpaceGeometry.solidLayer()),
                                    buffers.getBuffer(SpaceGeometry.glowLayer()), pose.last().pose(), game.level.getGameTime());
                            pad.berth(offset);
                            buffers.endBatch(SpaceGeometry.solidLayer());
                            buffers.endBatch(SpaceGeometry.glowLayer());
                        }
                    }
                }
            }
            return;
        }
        if (game.level != null && (game.level.dimension() == net.minecraft.world.level.Level.NETHER
                || game.level.dimension() == net.minecraft.world.level.Level.OVERWORLD)
                && TravelNetwork.view.getBoolean("drill") && TravelNetwork.view.contains("drillSites")) {
            var sites = TravelNetwork.view.getList("drillSites", Tag.TAG_COMPOUND);
            boolean nether = game.level.dimension() == net.minecraft.world.level.Level.NETHER;
            var buffers = game.renderBuffers().bufferSource();
            double ticks = game.level.getGameTime() + (double)event.getPartialTick().getGameTimeDeltaPartialTick(false);
            boolean drewAny = false;
            for (int i = 0; i < sites.size(); i++) {
                var site = sites.getCompound(i);
                double dx = site.getInt("x") + 0.5 - event.getCamera().getPosition().x;
                double dz = site.getInt("z") + 0.5 - event.getCamera().getPosition().z;
                if (dx * dx + dz * dz >= 320.0 * 320.0) continue;
                var pose = event.getPoseStack();
                pose.pushPose();
                pose.translate(dx, -event.getCamera().getPosition().y, dz);
                if (nether) {
                    SurfaceMegaRenderer.netherDrillColumn(pose, buffers, ticks, true);
                } else {
                    SurfaceMegaRenderer.overworldDrillColumn(pose, buffers, ticks, site.getInt("groundY"), true);
                }
                pose.popPose();
                drewAny = true;
            }
            if (drewAny) {
                buffers.endBatch(SpaceGeometry.solidLayer());
                buffers.endBatch(SpaceGeometry.glowLayer());
                buffers.endBatch(SciFiMachineRenderer.laserBeamLayer());
                buffers.endBatch(SciFiMachineRenderer.laserCoreLayer());
            }
            return;
        }
        if (!dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.isSpace(game.level.dimension())) return;
        if (!TravelNetwork.view.contains("rings")) return;
        var rings = TravelNetwork.view.getList("rings", Tag.TAG_COMPOUND);
        if (rings.isEmpty()) return;
        var buffers = game.renderBuffers().bufferSource();
        var solid = buffers.getBuffer(SpaceGeometry.solidLayer());
        var glow = buffers.getBuffer(SpaceGeometry.glowLayer());
        var cam = event.getCamera().getPosition();
        double ticks = game.level.getGameTime() + (double)event.getPartialTick().getGameTimeDeltaPartialTick(false);
        UnboundSpaceHud.capture(TravelNetwork.view.getString("world"),event.getModelViewMatrix(),
                event.getProjectionMatrix(),cam,ticks);
        var poseMat = event.getPoseStack().last().pose();
        var geometry = new SpaceGeometry(solid, glow, poseMat, ticks);
        var bodies = dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.bodies(game.level.dimension());
        geometry.setOccluders(SpaceGeometry.buildOccluders(poseMat, bodies, cam));
        double far = Math.min(game.gameRenderer.getDepthFar()*0.42,Math.max(56.0,game.options.getEffectiveRenderDistance()*11.0));
        var sorted = new java.util.ArrayList<net.minecraft.nbt.CompoundTag>(rings.size());
        for (int index = 0; index < rings.size(); index++) sorted.add(rings.getCompound(index));
        sorted.sort((a, b) -> {
            double da = new net.minecraft.world.phys.Vec3(a.getDouble("x"), a.getDouble("y"), a.getDouble("z")).distanceToSqr(cam);
            double db = new net.minecraft.world.phys.Vec3(b.getDouble("x"), b.getDouble("y"), b.getDouble("z")).distanceToSqr(cam);
            return Double.compare(db, da);
        });
        for (var ring : sorted) {
            geometry.station(ring, cam, far);
        }
        buffers.endBatch(SpaceGeometry.solidLayer());
        buffers.endBatch(SpaceGeometry.glowLayer());
    }
}
