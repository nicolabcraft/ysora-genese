package fr.galacticscience.gscore.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

import fr.galacticscience.gscore.core.GenesisCoreBlockEntity;
import fr.galacticscience.gscore.oxygen.OxygenRegistry;
import fr.galacticscience.gscore.registry.ModBlockEntities;

/**
 * Client only: the light animated parts of two blocks. The block models of the Oxygen Collector (without its fan blades) and of
 * the Genesis Core (without its crystal) are static; the missing part is a separate model that a block entity renderer draws
 * turned. Both renderers only exist for blocks that already have a block entity, stop at 64 blocks and can be switched off in
 * {@code gscore-client.toml} ({@code blockAnimations}). Off, the part is drawn at rest, so that nothing disappears.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class BlockAnimations {
    /** Standalone models drawn by the renderers: assets/gscore/models/block/&lt;name&gt;.json. */
    public static final ModelResourceLocation COLLECTOR_ROTOR = part("oxygen_collector_rotor");
    public static final ModelResourceLocation CORE_CRYSTAL = part("genesis_core_crystal");

    /** Farthest distance, in blocks, at which the parts are drawn (the default of a block entity renderer, written down). */
    public static final int VIEW_DISTANCE = 64;

    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "block/" + name));
    }

    @SubscribeEvent
    public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        event.register(COLLECTOR_ROTOR);
        event.register(CORE_CRYSTAL);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(OxygenRegistry.OXYGEN_COLLECTOR_BE.get(), context -> new OxygenCollectorRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.GENESIS_CORE.get(), context -> new GenesisCoreRenderer());
    }

    /** Draws a standalone part with the pose already set (a full bright part keeps its glow). */
    static void draw(ModelResourceLocation id, PoseStack pose, MultiBufferSource buffer, int light) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        VertexConsumer consumer = buffer.getBuffer(RenderType.cutout());
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), consumer, null, model,
                1.0F, 1.0F, 1.0F, light, OverlayTexture.NO_OVERLAY);
    }

    private BlockAnimations() {
    }
}
