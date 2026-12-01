package fr.galacticscience.gscore.boss;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class GuardianModEvents {
    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CRATER_GUARDIAN.get(), CraterGuardian.createAttributes().build());
    }

    private GuardianModEvents() {
    }
}
