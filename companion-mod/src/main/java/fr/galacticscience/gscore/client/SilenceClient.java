package fr.galacticscience.gscore.client;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModEntities;
import fr.galacticscience.gscore.silence.SilenceHeart;
import fr.galacticscience.gscore.silence.SilenceShadow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Client only: the renderers of the Heart of the Silence, its orbs and its shadows. The dedicated server never loads this class. */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class SilenceClient {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SILENCE_HEART.get(), HeartRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_ORB.get(), context -> new ThrownItemRenderer<>(context, 2.2F, true));
        event.registerEntityRenderer(ModEntities.SILENCE_SHADOW.get(), ShadowRenderer::new);
    }

    /**
     * GeckoLib renderer: model {@code geo/entity/silence_heart.geo.json}, skin {@code textures/entity/silence_heart.png} and the
     * emissive layer {@code silence_heart_glowing.png} (the ember in the core and the marks of the rings).
     */
    public static final class HeartRenderer extends GeoEntityRenderer<SilenceHeart> {
        public HeartRenderer(EntityRendererProvider.Context context) {
            super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "silence_heart")));
            this.shadowRadius = 0.0F;
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        /** The death animation collapses the rings itself: no vanilla tilt on top of it. */
        @Override
        protected float getDeathMaxRotation(SilenceHeart animatable) {
            return 0.0F;
        }
    }

    /** A player model in the skin of the player that the shadow copies, a little see-through. */
    public static final class ShadowRenderer extends HumanoidMobRenderer<SilenceShadow, HumanoidModel<SilenceShadow>> {
        public ShadowRenderer(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
            addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        }

        @Override
        public ResourceLocation getTextureLocation(SilenceShadow shadow) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                var copied = shadow.getCopiedPlayer();
                if (copied.isPresent()) {
                    var info = connection.getPlayerInfo(copied.get());
                    if (info != null) {
                        return info.getSkin().texture();
                    }
                }
            }
            return DefaultPlayerSkin.getDefaultTexture();
        }

        @Override
        protected RenderType getRenderType(SilenceShadow shadow, boolean bodyVisible, boolean translucent, boolean glowing) {
            return RenderType.entityTranslucent(getTextureLocation(shadow));
        }
    }

    private SilenceClient() {
    }
}
