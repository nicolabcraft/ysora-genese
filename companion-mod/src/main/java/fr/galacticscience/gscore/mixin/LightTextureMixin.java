package fr.galacticscience.gscore.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.platform.NativeImage;

import fr.galacticscience.gscore.client.hud.AlarmLight;
import net.minecraft.client.renderer.LightTexture;

/**
 * Client only. Just before the light map is sent to the graphics card, {@link AlarmLight} tints it red and adds a red light to it while
 * the player stands in an air alarm: the whole room goes red and pulses, dark corners included, not only the lamps. Does nothing the rest
 * of the time (one test).
 */
@Mixin(value = LightTexture.class, remap = false)
public abstract class LightTextureMixin {
    @Final
    @Shadow(remap = false)
    private NativeImage lightPixels;

    @Inject(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"),
            remap = false)
    private void gscore$alarmTint(float partialTicks, CallbackInfo ci) {
        AlarmLight.tint(lightPixels, partialTicks);
    }
}
