package fr.galacticscience.gscore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lets the wreck switch on the bubble of the emergency module the moment it is built. Left alone, the Oxygen Distributor only
 * fills its room on its next refresh (up to 5 seconds later), and during those seconds the planet tick of Ad Astra eats the
 * leaves that feed the Oxygen Collector.
 */
@Mixin(targets = "earth.terrarium.adastra.common.blockentities.machines.OxygenDistributorBlockEntity", remap = false)
public interface OxygenDistributorInvoker {
    /** Floods the room from the distributor, marks it breathable and remembers it, as the distributor does every 5 seconds. */
    @Invoker(value = "tickOxygen", remap = false)
    void gscore$tickOxygen(ServerLevel level, BlockPos pos, BlockState state);

    /** Blocks of the bubble, for the test of the module. Called through here: reflection on the class trips on its client methods. */
    @Invoker(value = "distributedBlocksCount", remap = false)
    int gscore$bubbleCount();
}
