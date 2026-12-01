package fr.galacticscience.gscore.terraform;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Exposes the pylon energy buffer to cables on every side. It only accepts energy. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class PylonCapabilities {
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.TERRAFORMING_PYLON.get(),
                (pylon, side) -> pylon.getEnergy());
    }

    private PylonCapabilities() {
    }
}
