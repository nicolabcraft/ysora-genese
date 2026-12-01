package fr.galacticscience.gscore.engine;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Exposes the engine core to pipes and cables: items for the next ring, FE in for it and FE out from ring 4. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class EngineCapabilities {
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.STELLAR_ENGINE_CORE.get(),
                (engine, side) -> engine.getInventory());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.STELLAR_ENGINE_CORE.get(),
                (engine, side) -> engine.getEnergy());
    }

    private EngineCapabilities() {
    }
}
