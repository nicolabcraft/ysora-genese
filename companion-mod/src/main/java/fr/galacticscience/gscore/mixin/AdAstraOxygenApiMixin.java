package fr.galacticscience.gscore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.galacticscience.gscore.oxygen.OxygenRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Makes the planet wide and per block oxygen answers of Ad Astra follow the stage of Ysora. Without it, once the air is
 * breathable Ad Astra would still destroy leaves, grass and crops in the open (random tick of airless planets), stop the
 * natural spawn of animals and refuse torches and saplings.
 */
@Mixin(targets = "earth.terrarium.adastra.common.systems.OxygenApiImpl", remap = false)
public abstract class AdAstraOxygenApiMixin {
    @Inject(method = "hasOxygen(Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void gscore$planetAir(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (OxygenRules.airEverywhere(level)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hasOxygen(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void gscore$blockAir(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (OxygenRules.airAt(level, pos)) {
            cir.setReturnValue(true);
        }
    }
}
