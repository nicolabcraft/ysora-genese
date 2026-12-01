package fr.galacticscience.gscore.archive;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Exposes the Decoder to pipes and cables: items in on slot 0, items out of slot 1, energy in on every side. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class DecoderCapabilities {
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.DECODER.get(),
                (decoder, side) -> decoder.getItems());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.DECODER.get(),
                (decoder, side) -> decoder.getEnergyStorage());
    }

    private DecoderCapabilities() {
    }
}
