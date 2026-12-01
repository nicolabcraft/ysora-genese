package fr.galacticscience.gscore.gate;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Exposes the controller energy buffer to cables, on every side, input only. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class GateCapabilities {
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.GATE_CONTROLLER.get(),
                (gate, side) -> gate.getEnergy());
    }

    private GateCapabilities() {
    }
}
