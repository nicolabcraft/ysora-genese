package fr.galacticscience.gscore.boss;

import fr.galacticscience.gscore.GsCore;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Game bus events of the Crater Guardian. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class GuardianEvents {
    /** The damage a Guardian takes goes through its phase rules (shell, no skipped phase). */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof CraterGuardian guardian) {
            event.setNewDamage(guardian.adjustDamage(event.getSource(), event.getNewDamage()));
        }
    }

    private GuardianEvents() {
    }
}
