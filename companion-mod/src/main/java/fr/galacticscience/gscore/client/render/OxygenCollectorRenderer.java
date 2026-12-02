package fr.galacticscience.gscore.client.render;

import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.galacticscience.gscore.client.ClientConfig;
import fr.galacticscience.gscore.oxygen.OxygenCollectorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * The fan of the Oxygen Collector: the blades turn while the machine makes oxygen, speed up and slow down smoothly. Idle, the
 * blades rest. One float pair per collector in view, no allocation per frame.
 */
final class OxygenCollectorRenderer implements BlockEntityRenderer<OxygenCollectorBlockEntity> {
    /** Degrees per tick at full speed: one turn in a little under a second. */
    private static final float FULL_SPEED = 20.0F;
    /** Share of the gap to the target speed closed per tick. */
    private static final float EASING = 0.06F;
    /** Fan axis: the centre of the block in x and z (the rotor model is built around (8, y, 8)). */
    private static final float AXIS = 0.5F;

    private static final class Spin {
        float angle;
        float speed;
        float lastTime = Float.NaN;
    }

    private final Map<OxygenCollectorBlockEntity, Spin> spins = new WeakHashMap<>();

    @Override
    public void render(OxygenCollectorBlockEntity collector, float partialTick, PoseStack pose, MultiBufferSource buffer,
            int light, int overlay) {
        Level level = collector.getLevel();
        if (level == null) {
            return;
        }
        float angle = 22.5F;
        if (ClientConfig.BLOCK_ANIMATIONS.get()) {
            Spin spin = spins.computeIfAbsent(collector, key -> new Spin());
            float time = level.getGameTime() + partialTick;
            if (!Float.isNaN(spin.lastTime)) {
                float dt = Mth.clamp(time - spin.lastTime, 0.0F, 5.0F);
                float target = collector.isProducing() ? FULL_SPEED : 0.0F;
                spin.speed += (target - spin.speed) * Math.min(1.0F, EASING * dt);
                if (target == 0.0F && spin.speed < 0.05F) {
                    spin.speed = 0.0F;
                }
                spin.angle = (spin.angle + spin.speed * dt) % 360.0F;
            }
            spin.lastTime = time;
            angle = spin.angle;
        }
        pose.pushPose();
        pose.translate(AXIS, 0.0F, AXIS);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.translate(-AXIS, 0.0F, -AXIS);
        BlockAnimations.draw(BlockAnimations.COLLECTOR_ROTOR, pose, buffer, light);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return BlockAnimations.VIEW_DISTANCE;
    }
}
