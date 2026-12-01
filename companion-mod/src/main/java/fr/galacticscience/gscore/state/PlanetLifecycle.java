package fr.galacticscience.gscore.state;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Loads the planet state as soon as the server is up. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class PlanetLifecycle {
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        GenesisApi.syncMirror(event.getServer());
    }

    private PlanetLifecycle() {
    }
}
