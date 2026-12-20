package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.modmind.unbound_mega.machine.MachineEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import static dev.modmind.unbound_mega.machine.Machines.Role.*;

public final class MachineRenderer implements BlockEntityRenderer<MachineEntity> {
    static final java.util.Map<String,net.minecraft.client.resources.model.ModelResourceLocation> PARTS =
            java.util.stream.Stream.of("mass_launcher_base",
                    "ray_receiver_base",
                    "harvester_base",
                    "forge_base",
                    "elevator_base",
                    "mass_launcher_turret",
                    "mass_launcher_barrel",
                    "mass_launcher_capsule",
                    "ray_receiver_cradle",
                    "ray_receiver_lens",
                    "forge_ring",
                    "forge_crystal",
                    "harvester_ring",
                    "harvester_crystal",
                    "elevator_gantry",
                    "elevator_pulley",
                    "elevator_rail",
                    "elevator_weight",
                    "mining_shuttle","cargo_shuttle","drop_pod","piercer",
                    "landing_deck","logistics_deck","command_table","drill_collar",
                    "rift_pylon","launch_gantry","terminal_dock",
                    "elevator_cabin")
                    .collect(java.util.stream.Collectors.toUnmodifiableMap(n -> n, n ->
                            net.minecraft.client.resources.model.ModelResourceLocation.standalone(
                                    net.minecraft.resources.ResourceLocation.parse("unbound_mega:block/"+n))));
    private static final int FULL = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
    @Override public int getViewDistance() { return 384; }
    @Override public boolean shouldRenderOffScreen(MachineEntity m) {
        return true;
    }
    @Override public AABB getRenderBoundingBox(MachineEntity m) {
        int spread = switch (m.role()) {
            case MASS_LAUNCHER -> 160;
            case STELLAR_RAY_RECEIVER -> 54;
            case STELLAR_FORGE_CORE -> 28;
            case SPACE_ELEVATOR_BASE, MANTLE_DRILL_ANCHOR, RIFT_TAP_ANCHOR -> 16;
            case SPACE_ELEVATOR_TERMINAL -> 10;
            default -> 4;
        };
        return new AABB(m.getBlockPos()).inflate(spread, 2, spread).expandTowards(0, 304, 0).expandTowards(0, -360, 0);
    }

    record Draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        void part(String name, double y) { part(name,y,1,light); }
        void part(String name, double y, float stretch, int brightness) {
            var game = net.minecraft.client.Minecraft.getInstance();
            var model = game.getModelManager().getModel(PARTS.get(name));
            pose.pushPose();
            pose.translate(-.5,y,-.5);
            pose.scale(1,stretch,1);
            var layer = name.equals("launch_gantry") || name.equals("ray_receiver_lens")
                    ? RenderType.translucent() : RenderType.cutout();
            game.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(layer),
                    null,model,1,1,1,brightness,overlay);
            pose.popPose();
        }
        void yaw(double rad) { pose.mulPose(com.mojang.math.Axis.YP.rotation((float)rad)); }
        void tilt(double rad) { pose.mulPose(com.mojang.math.Axis.XP.rotation((float)rad)); }
        void glow(float y,float r,float height,int color) {
            tube(buffers.getBuffer(RenderType.debugQuads()), new Matrix4f(pose.last().pose()).translate(0,y,0),r,height,color);
        }
    }

    @Override public void render(MachineEntity m, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        double ticks = m.getLevel().getGameTime() + (double)partial;
        float age = (float)(ticks-m.lastPulseTick());
        boolean fx = !ShaderPass.SHADOW.getAsBoolean();
        var d = new Draw(pose,buffers,light,overlay);
        pose.pushPose();
        pose.translate(.5,0,.5);
        switch (m.role()) {
            case MASS_LAUNCHER -> {
                SciFiMachineRenderer.massLauncher(pose, buffers, m, ticks, age, light, overlay, fx);
                double phase = m.phase(ticks);
                d.yaw(Math.PI/2-phase);
                pose.translate(0,1.85,0);
                d.tilt(m.tilt(phase));
                if (fx && age >= 0 && age < 20) {
                    d.tilt(-m.tilt(phase));
                    double shot = m.phase(m.lastPulseTick());
                    d.yaw(phase-shot);
                    d.tilt(m.tilt(shot));
                    float flight = age * (3.8f + .32f*age);
                    if (age < 5) {
                        d.glow(4.4f,.24f+.30f*age,.065f,((int)(240-age*46)<<24)|0x66efff);
                        pose.pushPose();
                        pose.translate(0,4.4,0);
                        d.glow(-.08f,.35f-age*.06f,.22f,0xfffffad6);
                        for (int i=0;i<8;i++) {
                            pose.pushPose();
                            d.yaw(i*Math.PI/4+age*.21);
                            d.tilt(.65+.3*Math.cos(i*9+age));
                            d.glow(0,.028f,1.45f-age*.24f,i%2==0?0xffffbe4a:0xff7effff);
                            pose.popPose();
                        }
                        pose.popPose();
                    }
                    pose.translate(0,4.4+flight,0);
                    float scale = Math.min(1,(20-age)*.25f);
                    pose.scale(scale,scale,scale);
                    d.part("mass_launcher_capsule",0,1,FULL);
                    for(int i=0;i<12;i++) {
                        float span=Math.min(flight,16)/12;
                        d.glow(-(i+1)*span,.16f-.011f*i,span,((220-i*17)<<24)|(i<2?0xffecc2:0x35ddff));
                    }
                }
            }
            case STELLAR_RAY_RECEIVER -> SciFiMachineRenderer.rayReceiver(pose, buffers, m, ticks, light, overlay, fx);
            case STELLAR_FORGE_CORE -> {
                SciFiMachineRenderer.stellarForgeCore(pose, buffers, m, ticks, light, overlay, fx);
                if (fx && m.receivingDysonPower()) {
                    d.glow(2.6f,.045f,64,0xbaffdb69);
                    d.glow(2.6f,.13f,64,0x353deafa);
                    d.glow(2.6f+(float)(8-ticks*.18%8),.17f,.45f,0x9bafffff);
                }
                if (fx) Spectacle.forge(d,m,ticks,age);
            }
            case ORBITAL_HARVESTER_CORE -> {
                SciFiMachineRenderer.harvesterCore(pose, buffers, m, ticks, light, overlay, fx);
                if (fx && m.receivingDysonPower()) {
                    d.glow(2.2f,.045f,64,0xbaffdb69);
                    d.glow(2.2f,.13f,64,0x353deafa);
                    d.glow(2.2f+(float)(8-ticks*.18%8),.17f,.45f,0x9bafffff);
                }
                if (fx && !Spectacle.deepShaft() && (m.active() || age>=0 && age<9)) Spectacle.harvest(d,ticks,age);
            }
            case SPACE_ELEVATOR_BASE -> SurfaceMegaRenderer.spaceElevator(pose, buffers, m, ticks, light, overlay, fx);
            case SPACE_ELEVATOR_TERMINAL -> SurfaceMegaRenderer.spaceElevatorTerminal(pose, buffers, m, ticks, light, overlay, fx);
            case ORBITAL_DROP_RECEIVER, ORBITAL_DROP_SENDER -> {
                boolean sender = m.role() == ORBITAL_DROP_SENDER;
                SciFiMachineRenderer.dropPad(pose, buffers, sender, ticks, age, light, overlay, fx);
                if (!sender && age >= 0 && age < 29) {
                    float height = age < 12 ? 96 - age * 82 / 12f : 14 * (float)Math.pow(Math.max(0, 16 - age) / 4f, 2);
                    pose.translate(0, height + 0.59, 0);
                    if (age > 22) pose.scale(1, (29 - age) / 7f, 1);
                    d.part("drop_pod", 0, 1, FULL);
                    if (fx && height > 0) {
                        d.glow(1, .4f, 9, 0x69ff6614);
                        d.glow(1, .21f, 4, 0xeaffd460);
                        if (height <= 14) d.glow(-Math.min(4, height), .43f, Math.min(4, height), 0xf3aaffff);
                    }
                }
            }
            case MANTLE_DRILL_ANCHOR -> SurfaceMegaRenderer.mantleDrill(pose, buffers, m, ticks, light, overlay, fx);
            case RIFT_TAP_ANCHOR -> SurfaceMegaRenderer.riftTap(pose, buffers, m, ticks, light, overlay, fx);
            case PLANETARY_LOGISTICS_PAD -> {
                SciFiMachineRenderer.logisticsPad(pose, buffers, m, ticks, age, light, overlay, fx);
                if (!(age >= 0 && age < 17)) {
                    pose.scale(.78f, .78f, .78f);
                    d.part("cargo_shuttle", 1.18 + .1 * Math.sin(ticks * .13));
                }
            }
            case COMMAND_HOLOTABLE -> SciFiMachineRenderer.commandHolotable(pose, buffers, ticks, light, overlay, fx);
        }
        pose.popPose();
    }

    static void tube(VertexConsumer vertices, Matrix4f matrix, float radius, float height, int color) {
        int sides=radius<.18f?6:radius<.6f?16:48;
        double step=Math.PI*2/sides;
        float east=radius, south=0;
        for (int index = 1; index <= sides; index++) {
            float nextEast = radius * (float)Math.cos(index*step), nextSouth = radius * (float)Math.sin(index*step);
            vertices.addVertex(matrix, east, 0, south).setColor(color);
            vertices.addVertex(matrix, east, height, south).setColor(color);
            vertices.addVertex(matrix, nextEast, height, nextSouth).setColor(color);
            vertices.addVertex(matrix, nextEast, 0, nextSouth).setColor(color);
            east=nextEast;
            south=nextSouth;
        }
    }
}
