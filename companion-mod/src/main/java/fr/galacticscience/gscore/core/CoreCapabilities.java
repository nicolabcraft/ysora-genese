package fr.galacticscience.gscore.core;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Exposes the Genesis Core buffers to pipes and cables. Every side accepts input only. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class CoreCapabilities {
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.GENESIS_CORE.get(),
                (core, side) -> core.getInventory());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.GENESIS_CORE.get(),
                (core, side) -> core.getEnergy());
    }

    private CoreCapabilities() {
    }
}
