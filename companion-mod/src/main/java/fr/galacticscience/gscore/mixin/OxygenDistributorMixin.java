package fr.galacticscience.gscore.mixin;

import java.util.Set;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.galacticscience.gscore.oxygen.AirZones;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hands every Oxygen Distributor to the air zone alarm ({@link AirZones}) at the end of its tick: the blocks it flooded last time and
 * the block limit of Ad Astra tell whether its room leaks, is still supplied or has gone airless.
 */
@Mixin(targets = "earth.terrarium.adastra.common.blockentities.machines.OxygenDistributorBlockEntity", remap = false)
public abstract class OxygenDistributorMixin {
    @Final
    @Shadow(remap = false)
    private Set<BlockPos> lastDistributedBlocks;

    @Shadow(remap = false)
    private int limit;

    @Inject(method = "serverTick", at = @At("TAIL"), remap = false)
    private void gscore$airZone(ServerLevel level, long time, BlockState state, BlockPos pos, CallbackInfo ci) {
        AirZones.sample(level, time, pos, lastDistributedBlocks, limit);
    }
}
