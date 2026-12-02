package fr.galacticscience.gscore.client.intro;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Meridian as the cinematic draws it: a fuselage of eight flat sides (white plating, an orange band, an orange nose that heats
 * up, a dark tail), 28 blocks long, drawn at full brightness with vanilla concrete textures so that it needs no file of its own.
 * Client only. In model space the ship flies along +Z.
 */
final class CrashShipRenderer {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");
    private static final ResourceLocation ORANGE = ResourceLocation.withDefaultNamespace("textures/block/orange_concrete.png");
    private static final ResourceLocation GRAY = ResourceLocation.withDefaultNamespace("textures/block/gray_concrete.png");
    private static final int SIDES = 8;

    /**
     * @param pos       centre of the ship in the world
     * @param yaw       Minecraft yaw of its flight, in degrees
     * @param pitchDown how far the nose points below the horizon, in degrees
     * @param roll      roll around its own axis, in degrees
     * @param heat      0 cold, 1 white hot: the plating turns from white to orange
     */
    static void render(PoseStack stack, Camera camera, Vec3 pos, float yaw, float pitchDown, float roll, float heat) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 eye = camera.getPosition();
        stack.pushPose();
        stack.translate(pos.x - eye.x, pos.y - eye.y, pos.z - eye.z);
        stack.mulPose(Axis.YP.rotationDegrees(-yaw));
        stack.mulPose(Axis.XP.rotationDegrees(pitchDown));
        stack.mulPose(Axis.ZP.rotationDegrees(roll));
        PoseStack.Pose pose = stack.last();

        int plating = argb(1.0F, 1.0F, 1.0F - 0.30F * heat, 1.0F - 0.62F * heat);
        int nose = argb(1.0F, 1.0F, 1.0F - 0.25F * heat, 1.0F - 0.55F * heat);
        RenderType white = RenderType.entityCutoutNoCull(WHITE);
        RenderType orange = RenderType.entityCutoutNoCull(ORANGE);
        RenderType gray = RenderType.entityCutoutNoCull(GRAY);

        VertexConsumer consumer = buffers.getBuffer(white);
        segment(consumer, pose, -10.0F, 3.5F, -3.0F, 3.5F, plating);
        segment(consumer, pose, -1.0F, 3.5F, 10.0F, 3.5F, plating);
        buffers.endBatch(white);

        consumer = buffers.getBuffer(orange);
        segment(consumer, pose, -3.0F, 3.62F, -1.0F, 3.62F, nose);
        segment(consumer, pose, 10.0F, 3.5F, 15.0F, 0.7F, nose);
        buffers.endBatch(orange);

        consumer = buffers.getBuffer(gray);
        segment(consumer, pose, -12.5F, 2.3F, -10.0F, 3.5F, argb(1.0F, 0.75F, 0.68F, 0.62F));
        cap(consumer, pose, -12.5F, 2.3F, argb(1.0F, 0.45F, 0.40F, 0.38F));
        buffers.endBatch(gray);
        stack.popPose();
    }

    private static int argb(float a, float r, float g, float b) {
        return (Mth.clamp((int) (a * 255.0F), 0, 255) << 24) | (Mth.clamp((int) (r * 255.0F), 0, 255) << 16)
                | (Mth.clamp((int) (g * 255.0F), 0, 255) << 8) | Mth.clamp((int) (b * 255.0F), 0, 255);
    }

    /** One ring of flat sides between two cross sections. */
    private static void segment(VertexConsumer consumer, PoseStack.Pose pose, float z0, float r0, float z1, float r1, int color) {
        for (int k = 0; k < SIDES; k++) {
            float a0 = (float) (Math.PI * 2 * k / SIDES + Math.PI / SIDES);
            float a1 = (float) (Math.PI * 2 * (k + 1) / SIDES + Math.PI / SIDES);
            float mid = (a0 + a1) * 0.5F;
            float nx = Mth.cos(mid);
            float ny = Mth.sin(mid);
            vertex(consumer, pose, r0 * Mth.cos(a0), r0 * Mth.sin(a0), z0, 0.0F, 0.0F, nx, ny, 0.0F, color);
            vertex(consumer, pose, r0 * Mth.cos(a1), r0 * Mth.sin(a1), z0, 1.0F, 0.0F, nx, ny, 0.0F, color);
            vertex(consumer, pose, r1 * Mth.cos(a1), r1 * Mth.sin(a1), z1, 1.0F, 1.0F, nx, ny, 0.0F, color);
            vertex(consumer, pose, r1 * Mth.cos(a0), r1 * Mth.sin(a0), z1, 0.0F, 1.0F, nx, ny, 0.0F, color);
        }
    }

    /** A flat end, as a fan of eight triangles (quads with one corner repeated). */
    private static void cap(VertexConsumer consumer, PoseStack.Pose pose, float z, float radius, int color) {
        for (int k = 0; k < SIDES; k++) {
            float a0 = (float) (Math.PI * 2 * k / SIDES + Math.PI / SIDES);
            float a1 = (float) (Math.PI * 2 * (k + 1) / SIDES + Math.PI / SIDES);
            vertex(consumer, pose, 0.0F, 0.0F, z, 0.5F, 0.5F, 0.0F, 0.0F, -1.0F, color);
            vertex(consumer, pose, radius * Mth.cos(a0), radius * Mth.sin(a0), z, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, color);
            vertex(consumer, pose, radius * Mth.cos(a1), radius * Mth.sin(a1), z, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F, color);
            vertex(consumer, pose, 0.0F, 0.0F, z, 0.5F, 0.5F, 0.0F, 0.0F, -1.0F, color);
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            float nx, float ny, float nz, int color) {
        consumer.addVertex(pose.pose(), x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }

    private CrashShipRenderer() {
    }
}
