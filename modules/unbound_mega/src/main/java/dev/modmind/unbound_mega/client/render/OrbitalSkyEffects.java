package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import java.util.Random;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import static java.lang.Math.*;

public final class OrbitalSkyEffects extends DimensionSpecialEffects {
    private static final int SIDES = 192;
    private final DynamicTexture[] maps = new DynamicTexture[3];
    private final Sample[] stars = new Sample[6600];
    private String current = "";
    private record Sample(float east, float north, float depth, int color, float detail) {}

    public OrbitalSkyEffects() {
        super(Float.NaN, false, SkyType.NORMAL, true, false);
        Random random = new Random(8192);
        for (int index = 0; index < stars.length; index++) {
            double angle = random.nextDouble() * PI * 2;
            boolean belt = index >= 4200;
            double height = belt ? random.nextGaussian() * .094 : random.nextDouble() * 2 - 1;
            double width = sqrt(1 - height * height);
            float east = (float)(width * cos(angle));
            float north = (float)(height * .866 + east * .5);
            int tint = index % 9 == 0 ? 0xffdbad : index % 3 == 0 ? 0xb0daff : 0xe4edff;
            stars[index] = new Sample((float)(east * .866 - height * .5), north, (float)(width * sin(angle)),
                    tint | (belt ? 52 : 92 + random.nextInt(163)) << 24, belt ? .00086f : .00048f + random.nextFloat() * .00134f);
        }
    }

    @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float daylight) { return Vec3.ZERO; }
    @Override public boolean isFoggyAt(int east, int south) { return false; }
    @Override public float[] getSunriseColor(float time, float partial) { return null; }

    @Override public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f view, Camera camera,
                                       Matrix4f projection, boolean foggy, Runnable fog) {
        fog.run();
        // Let vanilla LevelRenderer.renderSky run when Unbound's native SpaceSky is driving this station's sky.
        return dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace.space(level) == null;
    }

    @Override public boolean renderClouds(ClientLevel level, int ticks, float partial, PoseStack stack,
            double x, double y, double z, Matrix4f view, Matrix4f projection) { return true; }

    void draw(ClientLevel level, float partial, Matrix4f view, boolean late) {
        var profile = TravelNetwork.view;
        double time = level.getGameTime() + (double) partial;
        double angle = PlanetAtlas.orbitalAngle(time);
        var nadir = new Matrix4f(view).rotateX(.83f);
        var space = new Matrix4f(nadir).rotateZ(.34f).rotateX((float)angle);
        int tex = RenderSystem.getShaderTexture(0);
        var tint = RenderSystem.getShaderColor().clone();
        int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        boolean testing = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        double[] range = new double[2];
        GL11.glGetDoublev(GL11.GL_DEPTH_RANGE, range);
        var shader = RenderSystem.getShader();
        boolean depth = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        int src = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dst = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        try {
            RenderSystem.setShaderColor(1,1,1,1);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            boolean pack = late;
            if (pack) GL11.glDepthRange(0.999985, 0.999998);
            else GL11.glDepthRange(1,1);
            RenderSystem.depthMask(pack);
            RenderSystem.enableBlend();
            if (pack) {
                RenderSystem.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            } else RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            if (level.dimension() != dev.modmind.unbound_mega.core.realm.OrbitalZones.DIMENSION) {
                var distant = new Matrix4f(view).rotateY(.74f).rotateX(-.92f).translate(0,0,30).scale(2.3f);
                vortex(buffer,distant,time);
                for (int band=0;band<2;band++) {
                    float width = band==0?.095f:.057f;
                    int color = band==0?0xffefb746:0xff190d37;
                    buffer.addVertex(distant,-width,1.9f,0).setColor(color);
                    buffer.addVertex(distant,width,1.9f,0).setColor(color);
                    buffer.addVertex(distant,.012f,0,0).setColor(color);
                    buffer.addVertex(distant,-.012f,0,0).setColor(color);
                }
                BufferUploader.drawWithShader(buffer.buildOrThrow());
                return;
            }
            for (int side = 0; side < 6; side++) {
                var face = new Matrix4f(view);
                if (side < 4) face.rotateY((float)(side * PI / 2));
                else face.rotateX((float)(side == 4 ? PI / 2 : -PI / 2));
                face.scale(48);
                buffer.addVertex(face, -1, -1, 1).setColor(0xff010310);
                buffer.addVertex(face, 1, -1, 1).setColor(0xff010310);
                buffer.addVertex(face, 1, 1, 1).setColor(0xff010310);
                buffer.addVertex(face, -1, 1, 1).setColor(0xff010310);
            }
            nebula(buffer, space);
            for (var star : stars) {
                float east = star.east * 34, north = star.north * 34, depthPos = star.depth * 34;
                float size = star.detail * 34;
                float side = abs(star.depth) > .5 ? size : 0;
                float forward = size - side;
                buffer.addVertex(space, east - side, north - size, depthPos - forward).setColor(star.color);
                buffer.addVertex(space, east + side, north - size, depthPos + forward).setColor(star.color);
                buffer.addVertex(space, east + side, north + size, depthPos + forward).setColor(star.color);
                buffer.addVertex(space, east - side, north + size, depthPos - forward).setColor(star.color);
            }
            var sunFrame = new Matrix4f(space).translate(0,0,31);
            for (int i=16;i>0;i--) annulus(buffer,sunFrame,0,1.1f+i*i*.029f,0x0cffae47);
            annulus(buffer,sunFrame,0,1.16f,0xfffff9db);
            for (int i=0;i<8;i++) {
                var ray = new Matrix4f(sunFrame).rotateZ((float)(i*PI/4)).scale(1, i%2==0?.32f:.16f,1);
                column(buffer,ray,.043f,0x85fff5c4);
            }
            if (profile.contains("preset") && level.dimension().location().toString().equals(profile.getString("world"))) {
                String preset = profile.getString("preset");
                String machine = profile.getString("machine");
                boolean forge = machine.equals("stellar_forge") || preset.equals("stellar_forge") || preset.equals("black_hole");
                boolean rift = machine.equals("wormhole_tap") || preset.equals("wormhole_tap");
                boolean drill = machine.equals("mantle_drill") || preset.equals("mantle_drill");
                if (rift) {
                    vortex(buffer,new Matrix4f(view).rotateX((float)(PI/2)).translate(0,0,24).scale(17),time);
                    BufferUploader.drawWithShader(buffer.buildOrThrow());
                    return;
                }
                if (forge || machine.equals("dyson_ring") || preset.equals("dyson_ring")) preset="sun_dyson";
                if (drill) preset="mantle_drill";
                if (!java.util.Set.of("earth","moon","mercury","jupiter","mars","sun_dyson","mantle_drill").contains(preset)) {
                    String texture=profile.getString("texture").toLowerCase(java.util.Locale.ROOT);
                    if (texture.contains("lava") || texture.contains("magma") || texture.contains("volcan")) preset="mantle_drill";
                    else if (texture.contains("star") || texture.contains("sun")) preset="sun_dyson";
                    else preset=preset+"|"+texture;
                }
                if (forge || drill || machine.equals("orbital_harvester")) nadir = new Matrix4f(view).rotateX((float)(PI/2));
                if (!current.equals(preset)) bake(preset);
                double phase = toRadians(time * profile.getDouble("speed"));
                float radius = switch (current) {
                    case "black_hole" -> 8.5f;
                    case "sun_dyson" -> 12.2f;
                    default -> (float)min(20.5, max(17.5, 13 * profile.getDouble("scale")));
                };
                var orbit = new Matrix4f(nadir).translate(0, 0, 24);
                if (forge) {
                    radius=19.5f;
                    phase=time*.006;
                    orbit.rotateZ((float)(time*.002));
                }
                int glow = switch (current) {
                    case "earth" -> 0x43dfff;
                    case "moon" -> 0xb0c6ed;
                    case "mercury" -> 0xffb677;
                    case "mars" -> 0xff6436;
                    case "jupiter" -> 0xffdfac;
                    case "sun_dyson" -> 0xffad21;
                    default -> 0xff9040;
                };
                var halo = new Matrix4f(orbit);
                float limb = radius / (float)sqrt(1 - radius * radius / 576);
                for (int layer = 0; layer < 9; layer++) {
                    float inner = limb * (.97f + layer * .015f);
                    annulus(buffer, halo, inner, inner + limb * .016f, glow | (9 - layer) * 10 << 24);
                }
                if (current.equals("black_hole")) singularity(buffer, halo, radius, phase);
                else {
                    boolean sun = current.equals("sun_dyson") && !forge && (machine.equals("dyson_ring") || profile.contains("stage"));
                    int swarm = dev.modmind.unbound_mega.core.travel.Orbit.swarm(profile.getLong("sails"),profile.getLong("nodes"));
                    double coverage = profile.getInt("stage") + (swarm==0 ? 0 : .25 + swarm/180.0);
                    if (sun) {
                        coverage=max(.35,coverage);
                        shell(buffer, orbit, radius, coverage, time, false);
                    }
                    BufferUploader.drawWithShader(buffer.buildOrThrow());
                    drawPlanet(orbit, radius, phase, angle);
                    RenderSystem.setShader(GameRenderer::getPositionColorShader);
                    buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                    if (sun) shell(buffer, orbit, radius, coverage, time, true);
                    if (forge) corona(buffer,orbit,limb,time);
                }
                if (profile.contains("beam") && !forge && !drill && !machine.equals("orbital_harvester")) {
                    var beam = new Matrix4f(view).translate(0, -6, 6).rotateX(-2.12f);
                    int color = profile.getInt("beam") & 0xffffff;
                    column(buffer, beam, .34f, color | 0x39_000000);
                    column(buffer, beam, .108f, color | 0xed_000000);
                    column(buffer, beam, .038f, 0xfffaffff);
                }
            }
            var mesh = buffer.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
        } finally {
            GL11.glDepthRange(range[0],range[1]);
            RenderSystem.depthFunc(depthFunc);
            if (!testing) RenderSystem.disableDepthTest();
            RenderSystem.setShaderColor(tint[0],tint[1],tint[2],tint[3]);
            RenderSystem.setShaderTexture(0,tex);
            RenderSystem.setShader(() -> shader);
            RenderSystem.depthMask(depth);
            RenderSystem.blendFuncSeparate(src, dst, srcAlpha, dstAlpha);
            if (!blend) RenderSystem.disableBlend();
            if (cull) RenderSystem.enableCull();
        }
    }

    // Painter order keeps the far disk behind the shadow at a common far depth.
    private static void singularity(VertexConsumer out, Matrix4f plane, float radius, double phase) {
        var lens = new Matrix4f(plane).rotateZ(-.29f).scale(radius);
        for (int i = 12; i > 0; i--) {
            annulus(out, lens, 1, 1 + i * .047f, 0x11ff6821);
        }
        var disk = new Matrix4f(lens).scale(1, .206f, 1);
        accretion(out, disk, phase, 0);
        annulus(out, lens, 0, 1.004f, 0xff000006);
        annulus(out, lens, 1.004f, 1.025f, 0xffffe7a2);
        annulus(out, lens, 1.025f, 1.056f, 0xcfff8226);
        annulus(out, lens, 1.08f, 1.093f, 0xafffb046);
        annulus(out, new Matrix4f(lens).scale(1.24f, 1.14f, 1), 1, 1.016f, 0x74ffca83);
        accretion(out, disk, phase, SIDES / 2);
    }

    private static void accretion(VertexConsumer out, Matrix4f disk, double phase, int start) {
        for (int band = 0; band < 16; band++) {
            float r = 1.12f + band * .106f;
            int tint = band < 3 ? 0xffedaa : band < 8 ? 0xff9b32 : 0xf45116;
            for (int i = start; i < start + SIDES / 2; i++) {
                double a = i * 2 * PI / SIDES, b = (i + 1) * 2 * PI / SIDES;
                double swirl = sin(5 * a - phase * 13 / r + band * .74) + .55 * cos(11 * a - phase * 19 / r);
                int alpha = (int)((145 + 49 * swirl) * (16 - band) / 16);
                int color = tint | alpha << 24;
                float x = (float)cos(a), y = (float)sin(a), u = (float)cos(b), v = (float)sin(b);
                float edge = r + .108f;
                out.addVertex(disk, x*r, y*r, 0).setColor(color);
                out.addVertex(disk, x*edge, y*edge, 0).setColor(color);
                out.addVertex(disk, u*edge, v*edge, 0).setColor(color);
                out.addVertex(disk, u*r, v*r, 0).setColor(color);
            }
        }
    }

    private static void column(VertexConsumer buffer, Matrix4f matrix, float width, int color) {
        buffer.addVertex(matrix, -width, 0, 0).setColor(color);
        buffer.addVertex(matrix, width, 0, 0).setColor(color);
        buffer.addVertex(matrix, width, 19, 0).setColor(color);
        buffer.addVertex(matrix, -width, 19, 0).setColor(color);
    }

    private static void annulus(VertexConsumer buffer, Matrix4f matrix, float inner, float outer, int color) {
        int segments=outer<2?48:SIDES;
        for (int index = 0; index < segments; index++) {
            double angle = index * 2 * PI / segments;
            float east = (float)cos(angle), north = (float)sin(angle);
            float nextEast = (float)cos(angle + 2 * PI / segments), nextNorth = (float)sin(angle + 2 * PI / segments);
            buffer.addVertex(matrix, east * inner, north * inner, 0).setColor(color);
            buffer.addVertex(matrix, east * outer, north * outer, 0).setColor(color);
            buffer.addVertex(matrix, nextEast * outer, nextNorth * outer, 0).setColor(color);
            buffer.addVertex(matrix, nextEast * inner, nextNorth * inner, 0).setColor(color);
        }
    }

    // The sky layers share one depth. Draw the far arcs before the photosphere.
    private static void shell(VertexConsumer out, Matrix4f orbit, float radius, double coverage, double time, boolean near) {
        for (int layer = 0; layer < 7; layer++) {
            int segments = (int)(SIDES * min(1, max(0, coverage - layer)));
            float r = dev.modmind.unbound_mega.core.OrbitalRules.ringRadius(radius, layer);
            var frame = new Matrix4f(orbit).rotateZ(.32f + layer * 1.24f).rotateX(.89f + .12f * layer);
            double step = 2 * PI / SIDES;
            for (int i = 0; i < segments; i++) {
                double angle = i * step + time * (layer % 2 == 0 ? .0011 : -.0008);
                if ((sin(angle + step / 2) < 0) != near) continue;
                float x = (float)cos(angle), y = (float)sin(angle);
                float u = (float)cos(angle + step * .965), v = (float)sin(angle + step * .965);
                float width = i % 12 == 0 ? .56f : .26f;
                for (int band = 0; band < 3; band++) {
                    float a = r + (band == 0 ? -width : band == 1 ? -.09f : .09f);
                    float b = r + (band == 0 ? -.09f : band == 1 ? .09f : width);
                    int tint = band == 1 ? 0xffffef94 : i % 12 == 0 ? 0xffffbc39 : band == 0 ? 0xff833812 : 0xffd78a27;
                    out.addVertex(frame, x*a, y*a, 0).setColor(tint);
                    out.addVertex(frame, x*b, y*b, 0).setColor(tint);
                    out.addVertex(frame, u*b, v*b, 0).setColor(tint);
                    out.addVertex(frame, u*a, v*a, 0).setColor(tint);
                }
            }
        }
    }

    private static void vortex(VertexConsumer out, Matrix4f frame, double time) {
        for (int band=35;band>=0;band--) {
            float radius=.14f+band*.026f;
            var arc=new Matrix4f(frame).rotateZ((float)(time*.018+radius*5)).scale(1,.67f,1);
            annulus(out,arc,radius,radius+.037f,((36-band)*5<<24) | (band%6==0?0x4ffaff:0x8228ed));
        }
        annulus(out,frame,0,.141f,0xff080319);
        annulus(out,frame,.14f,.158f,0xffcffaff);
    }

    private static void corona(VertexConsumer out, Matrix4f frame, float limb, double time) {
        annulus(out,frame,limb*.978f,limb,0xfffff5ae);
        for (int ray=0;ray<96;ray++) {
            float size=(float)(.06+.035*sin(ray*19+time*.09)+.018*cos(time*.17+ray));
            var curl=new Matrix4f(frame).rotateZ((float)(ray*PI/48+time*.001)).translate(limb,0,0).scale(size*limb);
            annulus(out,curl,.4f,1.6f,0x44ff9223);
            annulus(out,curl,.79f,.93f,0xadffffac);
        }
    }

    private static void nebula(VertexConsumer out, Matrix4f space) {
        var belt = new Matrix4f(space).rotateZ(.524f);
        for (int i=0; i<112; i++) {
            float a = (float)(i * PI / 56);
            var patch = new Matrix4f(belt).rotateY(a).rotateX((float)(.06*sin(7*a)+.044*cos(17*a)))
                    .translate(0,0,39).scale(2.4f, (float)(3.9+1.8*sin(13*a)),1);
            int tint = sin(5*a) > 0 ? 0x086339c6 : 0x073878d9;
            for (int j=1;j<=6;j++) {
                float size = j*.22f;
                out.addVertex(patch,-size,0,0).setColor(tint);
                out.addVertex(patch,0,size,0).setColor(tint);
                out.addVertex(patch,size,0,0).setColor(tint);
                out.addVertex(patch,0,-size,0).setColor(tint);
            }
        }
    }

    private void bake(String preset) {
        current = preset;
        if (preset.equals("black_hole")) return;
        int layers = preset.equals("earth") ? 3 : 1;
        for (int i=0;i<layers;i++) {
            if (maps[i] == null) {
                maps[i] = new DynamicTexture(PlanetAtlas.WIDTH,PlanetAtlas.HEIGHT,false);
                Minecraft.getInstance().getTextureManager().register(
                        ResourceLocation.fromNamespaceAndPath("unbound_mega","orbit/layer_"+i), maps[i]);
            }
        }
        int separator=preset.indexOf('|');
        if (separator>=0 && loadSurface(preset.substring(separator+1))) return;
        for (int y=0;y<PlanetAtlas.HEIGHT;y++) for (int x=0;x<PlanetAtlas.WIDTH;x++) {
            var p = PlanetAtlas.sample(preset,x,y);
            maps[0].getPixels().setPixelRGBA(x,y,p.surface());
            if (layers>1) {
                maps[1].getPixels().setPixelRGBA(x,y,p.night());
                maps[2].getPixels().setPixelRGBA(x,y,p.cloud());
            }
        }
        for (int i=0;i<layers;i++) {
            maps[i].upload();
            maps[i].setFilter(true,false);
        }
    }

    private boolean loadSurface(String texture) {
        var location=ResourceLocation.tryParse(texture);
        if (location==null || !texture.endsWith(".png")) return false;
        var resource=Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isEmpty()) return false;
        try (var stream=resource.get().open(); var image=com.mojang.blaze3d.platform.NativeImage.read(stream)) {
            for (int row=0;row<PlanetAtlas.HEIGHT;row++) for (int col=0;col<PlanetAtlas.WIDTH;col++) {
                int pixel=image.getPixelRGBA(col*image.getWidth()/PlanetAtlas.WIDTH,row*image.getHeight()/PlanetAtlas.HEIGHT);
                if ((pixel>>>24)<128) return false;
                maps[0].getPixels().setPixelRGBA(col,row,pixel);
            }
            maps[0].upload();
            maps[0].setFilter(true,false);
            return true;
        } catch (java.io.IOException invalidImage) {
            return false;
        }
    }

    // Only the visible spherical cap is tessellated. Its last row is the exact tangent circle.
    private record Point(float x,float y,float z,float u,float v) {}
    private Point[][] cap;
    private float lastRadius;
    private void cap(float radius) {
        if (cap != null && lastRadius == radius) return;
        lastRadius = radius;
        cap = new Point[49][SIDES+1];
        for (int j=0;j<cap.length;j++) {
            double theta = acos(radius/24) * j/(cap.length-1);
            for (int i=0;i<=SIDES;i++) {
                double a = i*2*PI/SIDES;
                float x = (float)(sin(theta)*cos(a)), y = (float)(sin(theta)*sin(a)), z = (float)-cos(theta);
                cap[j][i] = new Point(x,y,z,(float)(.5+atan2(x,-z)/(2*PI)),(float)(.5+asin(y)/PI));
            }
        }
    }

    private void drawPlanet(Matrix4f orbit, float radius, double spin, double angle) {
        cap(radius);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        int layers = current.equals("earth") ? 3 : 1;
        double sx = PlanetAtlas.sunlight(1,0,0,angle), sy = PlanetAtlas.sunlight(0,1,0,angle);
        double sz = PlanetAtlas.sunlight(0,0,1,angle);
        for (int layer=0;layer<layers;layer++) {
            RenderSystem.setShaderTexture(0,maps[layer].getId());
            var out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float shift = (float)IEEEremainder(spin*(layer==2?1.18:1)/(2*PI),1);
            var frame = new Matrix4f(orbit).scale(radius);
            for (int j=0;j<cap.length-1;j++) for (int i=0;i<SIDES;i++) {
                for (int k=0;k<4;k++) {
                    var p = cap[j+(k>>1)][i+(k==1||k==2?1:0)];
                    double light = p.x*sx + p.y*sy + p.z*sz;
                    double daylight = min(1,max(0,light*1.6+.14));
                    double dusk = max(0,1-abs(light)*7);
                    int color = current.equals("sun_dyson") || current.equals("mantle_drill") ? -1 : layer==1 ?
                            ((int)(255*(1-daylight))<<24) | 0xffffff :
                            0xff000000 | (int)min(255,13+242*daylight+180*dusk)<<16
                            | (int)min(255,23+232*daylight+42*dusk)<<8 | (int)(49+206*daylight);
                    float flow=current.equals("sun_dyson")?(float)(.014*sin(p.v*68+spin*19)+.02*cos(p.u*33-spin*12)):0;
                    out.addVertex(frame,p.x,p.y,p.z).setUv(p.u+shift+flow,p.v+flow*.6f).setColor(color);
                }
            }
            BufferUploader.drawWithShader(out.buildOrThrow());
        }
    }
}
