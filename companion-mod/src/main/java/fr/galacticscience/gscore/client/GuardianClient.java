package fr.galacticscience.gscore.client;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.boss.CraterGuardian;
import fr.galacticscience.gscore.registry.ModEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Client only: the renderers. The dedicated server never loads this class. */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class GuardianClient {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CRATER_GUARDIAN.get(), GuardianRenderer::new);
        event.registerEntityRenderer(ModEntities.REGOLITH_BOULDER.get(), context -> new ThrownItemRenderer<>(context, 2.5F, false));
    }

    /**
     * GeckoLib renderer: model {@code geo/entity/crater_guardian.geo.json}, skin {@code textures/entity/crater_guardian.png}
     * and the emissive layer {@code crater_guardian_glowing.png} (eyes, heart, veins), drawn at full brightness.
     */
    public static final class GuardianRenderer extends GeoEntityRenderer<CraterGuardian> {
        public GuardianRenderer(EntityRendererProvider.Context context) {
            super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "crater_guardian")));
            this.shadowRadius = 1.4F;
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        /** The death animation lays the golem down itself: no vanilla tilt on top of it. */
        @Override
        protected float getDeathMaxRotation(CraterGuardian animatable) {
            return 0.0F;
        }
    }

    private GuardianClient() {
    }
}
