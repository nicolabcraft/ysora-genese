package fr.galacticscience.gscore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.galacticscience.gscore.oxygen.BreathSystem;
import fr.galacticscience.gscore.oxygen.OxygenRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Makes the planet wide and per block oxygen answers of Ad Astra follow the stage of Ysora. Without it, once the air is
 * breathable Ad Astra would still destroy leaves, grass and crops in the open (random tick of airless planets), stop the
 * natural spawn of animals and refuse torches and saplings.
 *
 * <p>It also replaces what Ad Astra does to a creature that lacks air (2 hit points at once every second and an emptied
 * bubble bar) by the breath reserve of {@link BreathSystem}.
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

    private static final String ENTITY_TICK = "entityTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V";

    @Inject(method = ENTITY_TICK, at = @At("HEAD"), remap = false)
    private void gscore$breathBegin(ServerLevel level, LivingEntity entity, CallbackInfo ci) {
        BreathSystem.begin(entity);
    }

    /** The damage Ad Astra deals when the creature has no air: the reserve and the growing damage of the breath system. */
    @Redirect(method = ENTITY_TICK, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), remap = false)
    private boolean gscore$breathDamage(LivingEntity entity, DamageSource source, float amount) {
        return BreathSystem.suffocate(entity, source, amount);
    }

    /** Ad Astra empties the bubble bar (air supply -80) when it hurts; the breath system shows its own alert instead. */
    @Redirect(method = ENTITY_TICK, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setAirSupply(I)V"), remap = false)
    private void gscore$keepBubbles(LivingEntity entity, int airSupply) {
        if (!BreathSystem.enabled()) {
            entity.setAirSupply(airSupply);
        }
    }

    @Inject(method = ENTITY_TICK, at = @At("RETURN"), remap = false)
    private void gscore$breathEnd(ServerLevel level, LivingEntity entity, CallbackInfo ci) {
        BreathSystem.end(entity);
    }
}
