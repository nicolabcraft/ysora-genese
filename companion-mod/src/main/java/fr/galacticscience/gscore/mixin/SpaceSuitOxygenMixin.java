package fr.galacticscience.gscore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.galacticscience.gscore.oxygen.OxygenConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Makes the tank of the Ad Astra space suit last longer outside the air. Ad Astra takes 1 unit every 12 ticks during the tick of
 * the chestplate (a full tank of 1000 lasts 10 minutes); here only {@code suitConsumptionPercent} of those takes are kept, spread
 * evenly (50: 20 minutes). Takes made outside that tick (other mods, machines) are left alone.
 *
 * <p>The class of Ad Astra is named by string and never referenced: its interfaces come from a library the mod does not compile
 * against.
 */
@Mixin(targets = "earth.terrarium.adastra.common.items.armor.SpaceSuitItem", remap = false)
public abstract class SpaceSuitOxygenMixin {
    @Unique
    private static final ThreadLocal<Entity> GSCORE$WEARER = new ThreadLocal<>();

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
        if (wearer == null || percent >= 100) {
            return;
        }
        // Take number n (one every 12 ticks): kept when the running total of percent crosses a multiple of 100.
        long n = wearer.tickCount / 12;
        if (n * percent / 100 == (n - 1) * percent / 100) {
            ci.cancel();
        }
    }
}
