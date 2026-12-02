package fr.galacticscience.gscore.client;

import fr.galacticscience.gscore.GsCore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Set;

/**
 * Client only: blocks the advertising screens of other mods that open on their own when a world is joined. They cover the crash
 * intro, they are in English only, and they come back at every join with no setting to turn them off.
 * <ul>
 *     <li>Enhanced Celestials 6: "Enhanced Celestials 2 is here!" (links to Modrinth and CurseForge).</li>
 * </ul>
 * Matched by class name, so nothing breaks if a mod is removed or renames its screen.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class ForeignPopupsClient {
    private static final Set<String> BLOCKED = Set.of(
            "dev.corgitaco.enhancedcelestials.client.gui.EC2AnnouncementScreen");

    private ForeignPopupsClient() {
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() != null && BLOCKED.contains(event.getNewScreen().getClass().getName())) {
            event.setCanceled(true);
        }
    }
}
