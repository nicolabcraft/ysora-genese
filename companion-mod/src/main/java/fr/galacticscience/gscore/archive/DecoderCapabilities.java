package fr.galacticscience.gscore.archive;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import fr.galacticscience.gscore.side.SideAccess;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Exposes the Decoder to pipes and cables: items in on slot 0, items out of slot 1, energy in. Each face is set from the screen (see SideAccess); by default every face does all of it. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class DecoderCapabilities {
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.DECODER.get(),
                (decoder, side) -> SideAccess.items(decoder.getItems(), decoder, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.DECODER.get(),
                (decoder, side) -> SideAccess.energy(decoder.getEnergyStorage(), decoder, side));
    }

    private DecoderCapabilities() {
    }
}
