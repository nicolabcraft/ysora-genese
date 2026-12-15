package fr.galacticscience.gscore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.galacticscience.gscore.oxygen.OxygenConfig;
import fr.galacticscience.gscore.suit.SuitOxygen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Makes the tank of the Ad Astra space suit last longer outside the air. Ad Astra takes 1 unit every 12 ticks during the tick of
 * the chestplate (a full tank of 1000 lasts 10 minutes); here only {@code suitConsumptionPercent} of those takes are kept, spread
 * evenly (50: 20 minutes). Takes made outside that tick (other mods, machines) are left alone.
 *
 * <p>It also lets the oxygen tanks of the space equipment page feed the suit: once the tank of the suit is empty, the takes are
 * paid by the tanks (and the suit counts as having oxygen while they hold some). See {@link SuitOxygen}.
 *
 * <p>The class of Ad Astra is named by string and never referenced: its interfaces come from a library the mod does not compile
 * against.
 */
@Mixin(targets = "earth.terrarium.adastra.common.items.armor.SpaceSuitItem", remap = false)
public abstract class SpaceSuitOxygenMixin {
    @Unique
    private static final ThreadLocal<Entity> GSCORE$WEARER = new ThreadLocal<>();
    /** Set while the suit is asked about its own tank only, without the oxygen tanks. */
    @Unique
    private static final ThreadLocal<Boolean> GSCORE$OWN_TANK_ONLY = new ThreadLocal<>();

    @Shadow(remap = false)
    public static boolean hasOxygen(Entity entity) {
        throw new AssertionError();
    }

    @Inject(method = "inventoryTick", at = @At("HEAD"), remap = false)
    private void gscore$wearerIn(ItemStack stack, Level level, Entity entity, int slot, boolean selected, CallbackInfo ci) {
        GSCORE$WEARER.set(entity);
    }

    @Inject(method = "inventoryTick", at = @At("RETURN"), remap = false)
    private void gscore$wearerOut(ItemStack stack, Level level, Entity entity, int slot, boolean selected, CallbackInfo ci) {
        GSCORE$WEARER.remove();
    }

    @Inject(method = "consumeOxygen", at = @At("HEAD"), cancellable = true, remap = false)
    private void gscore$slowerTank(ItemStack stack, long amount, CallbackInfo ci) {
        Entity wearer = GSCORE$WEARER.get();
        int percent = OxygenConfig.suitConsumptionPercent();
        if (wearer == null) {
            return;
        }
        if (percent >= 100) {
            if (!gscore$suitHasOwnOxygen(wearer) && SuitOxygen.drain(wearer, amount) > 0) {
                ci.cancel();
            }
            return;
        }
        // Take number n (one every 12 ticks): kept when the running total of percent crosses a multiple of 100.
        long n = wearer.tickCount / 12;
        if (n * percent / 100 == (n - 1) * percent / 100) {
            ci.cancel();
            return;
        }
        // The take is due: when the suit itself is empty it is paid by the oxygen tanks the wearer has put on.
        if (!gscore$suitHasOwnOxygen(wearer) && SuitOxygen.drain(wearer, amount) > 0) {
            ci.cancel();
        }
    }

    /** True while the tank of the suit itself holds oxygen, whatever the oxygen tanks hold. */
    @Unique
    private static boolean gscore$suitHasOwnOxygen(Entity wearer) {
        GSCORE$OWN_TANK_ONLY.set(true);
        try {
            return hasOxygen(wearer);
        } finally {
            GSCORE$OWN_TANK_ONLY.remove();
        }
    }

    /** The suit has oxygen as long as the tanks of the wearer hold some: Ad Astra then sees no lack of air. */
    @Inject(method = "hasOxygen(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private static void gscore$tanksFeedSuit(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && !Boolean.TRUE.equals(GSCORE$OWN_TANK_ONLY.get()) && SuitOxygen.hasReserve(entity)) {
            cir.setReturnValue(true);
        }
    }
}
