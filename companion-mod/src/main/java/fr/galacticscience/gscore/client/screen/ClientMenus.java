package fr.galacticscience.gscore.client.screen;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client only: binds each machine menu to its screen. The dedicated server never loads this class. */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class ClientMenus {
    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.HARVESTER.get(), HarvesterScreen::new);
        event.register(ModMenus.COLLECTOR.get(), CollectorScreen::new);
        event.register(ModMenus.DECODER.get(), DecoderScreen::new);
        event.register(ModMenus.GENESIS_CORE.get(), CoreScreen::new);
    }

    private ClientMenus() {
    }
}
