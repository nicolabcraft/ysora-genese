package fr.galacticscience.gscore.core;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import fr.galacticscience.gscore.side.SideAccess;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Exposes the Genesis Core buffers to pipes and cables. Input only; each face can be turned off from the screen. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class CoreCapabilities {
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.GENESIS_CORE.get(),
                (core, side) -> SideAccess.items(core.getInventory(), core, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.GENESIS_CORE.get(),
                (core, side) -> SideAccess.energy(core.getEnergy(), core, side));
    }

    private CoreCapabilities() {
    }
}
