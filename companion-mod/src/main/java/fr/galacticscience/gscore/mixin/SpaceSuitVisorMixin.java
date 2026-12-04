package fr.galacticscience.gscore.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Client only. Ad Astra draws its helmet with two cubes: the shell ({@code head}) and the visor ({@code visor}). NeoForge's armor
 * layer sends both to the {@code armorCutoutNoCull} buffer, which cannot blend: a half transparent texel of the visor comes out
 * as a solid block, so the face would be hidden (or, with a fully transparent visor, there would be no visor at all).
 *
 * <p>Here the visor is taken out of that first pass and drawn right after it with {@code entityTranslucentCull} and the same
 * texture, so the smoked glass really lets the face show through. Only Ad Astra's own suit model is touched; the armor of other
 * mods goes through the same layer unchanged.
 *
 * <p>The armor layer calls {@code renderToBuffer} again for the enchantment glint: the visor is drawn only on the first call of a
 * model instance (the model is rebuilt for each armor piece of each frame).
 *
 * <p>Without this mixin the texture is still valid: the translucent texels come out opaque, which gives a plain dark visor.
 */
@Mixin(targets = "earth.terrarium.adastra.client.models.armor.SpaceSuitModel", remap = false)
public abstract class SpaceSuitVisorMixin {
    @Final
    @Shadow(remap = false)
    private ModelPart visor;

    @Final
    @Shadow(remap = false)
    private ResourceLocation texture;

    @Final
    @Shadow(remap = false)
    private HumanoidModel<LivingEntity> parentModel;

    @Unique
    private boolean gscore$visorDone;

    @Unique
    private boolean gscore$visorHidden;

    @Inject(method = "renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At("HEAD"), remap = false)
    private void gscore$hideVisor(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
        gscore$visorHidden = false;
        if (parentModel != null && texture != null && visor.visible) {
            visor.visible = false;
            gscore$visorHidden = true;
        }
    }

    @Inject(method = "renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At("TAIL"), remap = false)
    private void gscore$drawVisor(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
        if (!gscore$visorHidden) {
            return;
        }
        visor.visible = true;
        gscore$visorHidden = false;
        if (gscore$visorDone) {
            return;
        }
        gscore$visorDone = true;
        // the pose of the visor was copied from the head by the original method, which has just run
        visor.render(poseStack, Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(RenderType.entityTranslucentCull(texture)),
                light, overlay, color);
    }
}
