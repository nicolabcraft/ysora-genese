package fr.galacticscience.gscore.client.intro;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.ship.ShipModel;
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
 * The Meridian as the cinematic draws it: the volumes of {@code assets/gscore/ship/meridienne.json} (the same file the wreck on the
 * ground is built from), as textured faces at full brightness, with the colour of the hull going from white to orange as the ship
 * heats up. Also draws the emergency module the ship drops and the parachutes it opens. Client only.
 *
 * <p>In model space the ship flies along +Z, with its middle ({@link ShipModel#CENTER_Z}) at the position given to {@link #renderShip}.
 * The module is drawn in its own space: +Z up, its base on z = 0, its pivot at {@link #POD_CENTER}.
 */
final class CrashShipRenderer {
    /** Distance of the pivot of the module above its base, in blocks. */
    static final float POD_CENTER = 2.4F;
    /** Blocks of the world for one repeat of a 16 pixel texture: large, so that far away the pixels stay stable. */
    private static final float TILE = 8.0F;
    private static final String[] ORDER = {"white", "orange", "plate", "gray", "dark", "metal", "leaf", "glow", "glass"};

    private static Map<String, List<ShipModel.Quad>> shipQuads;
    private static Map<String, List<ShipModel.Quad>> podQuads;
    private static Map<String, List<ShipModel.Quad>> chuteQuads;

    private static Map<String, List<ShipModel.Quad>> grouped(List<ShipModel.Solid> solids) {
        Map<String, List<ShipModel.Quad>> out = new LinkedHashMap<>();
        for (ShipModel.Quad quad : ShipModel.quads(solids)) {
            out.computeIfAbsent(quad.material(), key -> new ArrayList<>()).add(quad);
        }
        return out;
    }

    private static synchronized void load() {
        if (shipQuads == null) {
            ShipModel model = ShipModel.get();
            shipQuads = grouped(model.ship);
            podQuads = grouped(model.pod);
            chuteQuads = grouped(model.chute);
        }
    }

    private static ResourceLocation texture(String material) {
        return ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "textures/entity/meridienne/" + material + ".png");
    }

    /**
     * Draws the ship, with the module under its belly when {@code podOnBoard}.
     *
     * @param pos         world position of the middle of the ship
     * @param orientation the turn of the ship (yaw, nose down, roll)
     * @param heat        0 cold, 1 white hot
     */
    static void renderShip(PoseStack stack, Camera camera, Vec3 pos, Quaternionf orientation, float heat, boolean podOnBoard) {
        load();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 eye = camera.getPosition();
        stack.pushPose();
        stack.translate(pos.x - eye.x, pos.y - eye.y, pos.z - eye.z);
        stack.mulPose(orientation);
        stack.translate(0.0, 0.0, -ShipModel.CENTER_Z);
        draw(buffers, stack.last(), shipQuads, heat);
        if (podOnBoard) {
            double[] mount = ShipModel.get().podMount;
            stack.pushPose();
            stack.translate(mount[0], mount[1], mount[2]);
            stack.mulPose(Axis.XP.rotationDegrees(90.0F));
            draw(buffers, stack.last(), podQuads, heat);
            stack.popPose();
        }
        stack.popPose();
    }

    /**
     * Draws the module on its own.
     *
     * @param pos  world position of its pivot
     * @param body turn of the module in a frame where +Y is its top
     */
    static void renderPod(PoseStack stack, Camera camera, Vec3 pos, Quaternionf body, float heat) {
        load();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 eye = camera.getPosition();
        stack.pushPose();
        stack.translate(pos.x - eye.x, pos.y - eye.y, pos.z - eye.z);
        stack.mulPose(body);
        stack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        stack.translate(0.0, 0.0, -POD_CENTER);
        draw(buffers, stack.last(), podQuads, heat);
        stack.popPose();
    }

    /**
     * Three canopies over the module, each held by four lines to a point of the rim of its base.
     *
     * @param open 0 folded, 1 fully open
     * @param time ticks, for the sway
     */
    static void renderChutes(PoseStack stack, Camera camera, Vec3 pos, Quaternionf body, float open, float time) {
        if (open <= 0.01F) {
            return;
        }
        load();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 eye = camera.getPosition();
        float spread = 6.0F * open;
        float height = 14.0F * open;
        float scale = 0.25F + 0.75F * open;
        Quaternionf toBody = new Quaternionf(body).rotateX((float) Math.toRadians(-90.0));
        List<float[]> lines = new ArrayList<>();
        stack.pushPose();
        stack.translate(pos.x - eye.x, pos.y - eye.y, pos.z - eye.z);
        for (int i = 0; i < 3; i++) {
            float angle = (float) Math.toRadians(120.0 * i + 20.0) + 0.05F * Mth.sin(time * 0.07F + i);
            float cx = Mth.cos(angle) * spread;
            float cz = Mth.sin(angle) * spread;
            float sway = 0.8F * Mth.sin(time * 0.09F + i * 2.0F) * open;
            stack.pushPose();
            stack.translate(cx + sway, height, cz);
            stack.mulPose(Axis.YP.rotationDegrees(-(float) Math.toDegrees(angle) + 90.0F));
            stack.mulPose(Axis.XP.rotationDegrees(-90.0F + 14.0F * open));
            stack.scale(scale, scale, scale);
            draw(buffers, stack.last(), chuteQuads, 0.0F);
            stack.popPose();
            // the lines: from four points of the rim of the canopy to one point of the rim of the base of the module
            // (the module's own y is the body's -z: the minus sign puts the anchor on the same side as its canopy)
            Vector3f anchor = new Vector3f(Mth.cos(angle) * 4.6F, -Mth.sin(angle) * 4.6F, 1.0F - POD_CENTER);
            anchor.rotate(toBody);
            for (int k = 0; k < 4; k++) {
                float a = (float) (Math.PI / 2 * k + angle);
                float rim = 4.6F * scale;
                lines.add(new float[] {anchor.x, anchor.y, anchor.z, cx + sway + Mth.cos(a) * rim, height + 0.4F * scale, cz + Mth.sin(a) * rim});
            }
        }
        for (float[] line : lines) {
            ribbon(buffers, stack.last(), line);
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(texture("metal")));
        stack.popPose();
    }

    private static void ribbon(MultiBufferSource.BufferSource buffers, PoseStack.Pose pose, float[] line) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture("metal")));
        Vector3f a = new Vector3f(line[0], line[1], line[2]);
        Vector3f b = new Vector3f(line[3], line[4], line[5]);
        Vector3f along = new Vector3f(b).sub(a);
        Vector3f width = new Vector3f(along).cross(new Vector3f(0.0F, 1.0F, 0.0F));
        if (width.lengthSquared() < 1.0E-6F) {
            width.set(1.0F, 0.0F, 0.0F);
        }
        width.normalize(0.07F);
        Vector3f normal = new Vector3f(along).cross(width).normalize();
        int color = 0xFFFFFFFF;
        vertex(consumer, pose, a.x - width.x, a.y - width.y, a.z - width.z, 0.0F, 0.0F, normal.x, normal.y, normal.z, color);
        vertex(consumer, pose, a.x + width.x, a.y + width.y, a.z + width.z, 1.0F, 0.0F, normal.x, normal.y, normal.z, color);
        vertex(consumer, pose, b.x + width.x, b.y + width.y, b.z + width.z, 1.0F, 1.0F, normal.x, normal.y, normal.z, color);
        vertex(consumer, pose, b.x - width.x, b.y - width.y, b.z - width.z, 0.0F, 1.0F, normal.x, normal.y, normal.z, color);
    }

    private static void draw(MultiBufferSource.BufferSource buffers, PoseStack.Pose pose, Map<String, List<ShipModel.Quad>> quads, float heat) {
        for (String material : ORDER) {
            List<ShipModel.Quad> list = quads.get(material);
            if (list == null) {
                continue;
            }
            boolean glass = material.equals("glass");
            RenderType type = glass ? RenderType.entityTranslucent(texture(material)) : RenderType.entityCutoutNoCull(texture(material));
            VertexConsumer consumer = buffers.getBuffer(type);
            int color = color(material, heat);
            for (ShipModel.Quad quad : list) {
                float[] p = quad.pos();
                float[] t = quad.uv();
                float[] n = quad.normal();
                for (int i = 0; i < 4; i++) {
                    vertex(consumer, pose, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], t[i * 2] / TILE, t[i * 2 + 1] / TILE, n[0], n[1], n[2], color);
                }
            }
            buffers.endBatch(type);
        }
    }

    /** The plating turns from white to orange when hot, the dark parts glow a little warm; the lamps and the leaves stay as they are. */
    private static int color(String material, float heat) {
        return switch (material) {
            case "white", "plate" -> argb(1.0F, 1.0F, 1.0F - 0.30F * heat, 1.0F - 0.62F * heat);
            case "orange" -> argb(1.0F, 1.0F, 1.0F - 0.25F * heat, 1.0F - 0.55F * heat);
            case "gray", "dark", "metal" -> argb(1.0F, 1.0F, 1.0F - 0.22F * heat, 1.0F - 0.40F * heat);
            case "glass" -> argb(0.62F, 1.0F, 1.0F - 0.20F * heat, 1.0F - 0.40F * heat);
            default -> 0xFFFFFFFF;
        };
    }

    private static int argb(float a, float r, float g, float b) {
        return (Mth.clamp((int) (a * 255.0F), 0, 255) << 24) | (Mth.clamp((int) (r * 255.0F), 0, 255) << 16)
                | (Mth.clamp((int) (g * 255.0F), 0, 255) << 8) | Mth.clamp((int) (b * 255.0F), 0, 255);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            float nx, float ny, float nz, int color) {
        consumer.addVertex(pose.pose(), x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }

    private CrashShipRenderer() {
    }
}
