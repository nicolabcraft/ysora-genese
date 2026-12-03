package fr.galacticscience.gscore.client;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModEntities;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client only: the Warden of the Vault wears the skin of a husk (the size comes from its scale attribute). */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class CivilizationClient {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.VAULT_WARDEN.get(), HuskRenderer::new);
    }

    private CivilizationClient() {
    }
}
