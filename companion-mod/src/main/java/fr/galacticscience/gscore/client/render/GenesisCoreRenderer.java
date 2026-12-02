package fr.galacticscience.gscore.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.galacticscience.gscore.client.ClientConfig;
import fr.galacticscience.gscore.core.GenesisCoreBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.Level;

/** The crystal of the Genesis Core: it turns slowly and floats a little inside its rings, always at full brightness. */
final class GenesisCoreRenderer implements BlockEntityRenderer<GenesisCoreBlockEntity> {
    /** Pivot of the crystal in the block: (8, 10.2, 8) pixels, where the model is built. */
    private static final float PIVOT_X = 0.5F;
    private static final float PIVOT_Y = 10.2F / 16.0F;
    private static final float PIVOT_Z = 0.5F;
    /** One turn in about 20 seconds. */
    private static final float DEGREES_PER_TICK = 0.9F;
    /** Float: 1 pixel up and down, one cycle in about 6 seconds. */
    private static final float BOB_BLOCKS = 1.0F / 16.0F;
    private static final float BOB_PER_TICK = 0.052F;

    @Override
    public void render(GenesisCoreBlockEntity core, float partialTick, PoseStack pose, MultiBufferSource buffer, int light,
            int overlay) {
        Level level = core.getLevel();
        if (level == null) {
            return;
        }
        float yaw = 22.5F;
        float lift = 0.0F;
        if (ClientConfig.BLOCK_ANIMATIONS.get()) {
            // a different phase per core, so that two cores side by side do not move in step
            float time = level.getGameTime() + partialTick + (core.getBlockPos().asLong() & 63L);
            yaw = (time * DEGREES_PER_TICK) % 360.0F;
            lift = (float) Math.sin(time * BOB_PER_TICK) * BOB_BLOCKS;
        }
        pose.pushPose();
        pose.translate(PIVOT_X, PIVOT_Y + lift, PIVOT_Z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-PIVOT_X, -PIVOT_Y, -PIVOT_Z);
        BlockAnimations.draw(BlockAnimations.CORE_CRYSTAL, pose, buffer, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return BlockAnimations.VIEW_DISTANCE;
    }
}
