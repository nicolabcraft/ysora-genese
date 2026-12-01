package fr.galacticscience.gscore.silence;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/** Mod bus events of the Heart of the Silence and of its shadows. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SilenceModEvents {
    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SILENCE_HEART.get(), SilenceHeart.createAttributes().build());
        event.put(ModEntities.SILENCE_SHADOW.get(), SilenceShadow.createAttributes().build());
    }

    private SilenceModEvents() {
    }
}
