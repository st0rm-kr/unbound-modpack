package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import static java.lang.Math.*;

/**
 * Deep-space sky & soft zenith solar-corona renderer for the Ringworld dimension.
 * The artificial sky arch band has been intentionally removed per user request.
 */
final class RingworldSkyEffects extends DimensionSpecialEffects {
    RingworldSkyEffects() {
        super(Float.NaN, false, SkyType.NORMAL, true, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float daylight) {
        return Vec3.ZERO;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float time, float partial) {
        return null;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f view, Camera camera,
                             Matrix4f projection, boolean foggy, Runnable fog) {
        fog.run();
        return false;
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partial, PoseStack stack,
                                double x, double y, double z, Matrix4f view, Matrix4f projection) {
        return true;
    }

    void draw(ClientLevel level, float partial, Matrix4f modelView, boolean shaderPack) {
        var game = Minecraft.getInstance();
        var sky = new Matrix4f(modelView);
        double archR = Math.min(120.0, Math.max(76.0, game.gameRenderer.getDepthFar() * 0.36));

        double[] prevDepthRange = new double[2];
        GL11.glGetDoublev(GL11.GL_DEPTH_RANGE, prevDepthRange);
        boolean prevDepthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        float[] prevTint = RenderSystem.getShaderColor().clone();
        int prevTex = RenderSystem.getShaderTexture(0);
        var mvStack = RenderSystem.getModelViewStack();
        mvStack.pushMatrix();
        mvStack.identity();
        RenderSystem.applyModelViewMatrix();
        try {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            if (shaderPack) {
                GL11.glDepthRange(0.999985, 0.999998);
                RenderSystem.enableDepthTest();
                RenderSystem.depthFunc(GL11.GL_LEQUAL);
            } else {
                RenderSystem.disableDepthTest();
            }
            RenderSystem.depthMask(false);
            GL11.glDepthMask(false);
            RenderSystem.disableCull();

            // Ringworld sky arch band intentionally removed per user request;
            // retain only the clean deep-space sky + soft zenith solar corona behind the Sun & Dyson Sphere.
            drawZenithCorona(sky, (float)(archR * 0.92), shaderPack);
        } finally {
            mvStack.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderColor(prevTint[0], prevTint[1], prevTint[2], prevTint[3]);
            RenderSystem.setShaderTexture(0, prevTex);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(prevDepthMask);
            GL11.glDepthMask(prevDepthMask);
            GL11.glDepthRange(prevDepthRange[0], prevDepthRange[1]);
        }
    }

    private static void drawZenithCorona(Matrix4f sky, float y, boolean shaderPack) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA, org.lwjgl.opengl.GL11.GL_ONE);
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        if (!shaderPack) {
            RenderSystem.disableDepthTest();
        }
        try {
            var buf = com.mojang.blaze3d.vertex.Tesselator.getInstance()
                    .begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
            int slices = 48;
            int rings = 16;
            float maxR = y * 0.54f;
            // 16 smooth Gaussian radial rings from zenith center into deep space (zero visible circular edge!)
            for (int ring = 0; ring < rings; ring++) {
                float u0 = ring / (float) rings;
                float u1 = (ring + 1) / (float) rings;
                float rIn = u0 * maxR;
                float rOut = u1 * maxR;
                int cIn = coronaColor(u0);
                int cOut = coronaColor(u1);
                for (int i = 0; i < slices; i++) {
                    double a0 = 2.0 * PI * i / slices;
                    double a1 = 2.0 * PI * (i + 1) / slices;
                    float c0 = (float)cos(a0), s0 = (float)sin(a0);
                    float c1 = (float)cos(a1), s1 = (float)sin(a1);
                    buf.addVertex(sky, c0 * rIn,  y, s0 * rIn).setColor(cIn);
                    buf.addVertex(sky, c1 * rIn,  y, s1 * rIn).setColor(cIn);
                    buf.addVertex(sky, c1 * rOut, y, s1 * rOut).setColor(cOut);
                    buf.addVertex(sky, c0 * rOut, y, s0 * rOut).setColor(cOut);
                }
            }
            var mesh = buf.build();
            if (mesh != null) com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
        } finally {
            RenderSystem.enableDepthTest();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static int coronaColor(float u) {
        if (u >= 1.0f) return 0x00ff8418;
        // Smooth Gaussian envelope multiplied by (1 - u^2)^2 so alpha reaches exact 0 with zero slope at u = 1
        double env = exp(-4.8 * u * u) * pow(1.0 - u * u, 2.0);
        int a = Math.max(0, Math.min(255, (int) round(42.0 * env)));
        int r = 255;
        int g = (int) round(244.0 - 110.0 * u);
        int b = (int) round(208.0 - 184.0 * Math.min(1.0, u * 1.3));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
