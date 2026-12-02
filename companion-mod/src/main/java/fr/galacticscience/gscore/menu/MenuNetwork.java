package fr.galacticscience.gscore.menu;

import java.util.Optional;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.core.StageRequirement;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * What the data slots of a menu cannot carry: text and item lists. Both packets go from the server to the player who has the
 * menu open, and are dropped when the open menu is not the one they name.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class MenuNetwork {
    private static final StreamCodec<RegistryFriendlyByteBuf, StageRequirement.ItemRequirement> ITEM = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, StageRequirement.ItemRequirement::ingredient,
            ByteBufCodecs.VAR_INT, StageRequirement.ItemRequirement::count,
            StageRequirement.ItemRequirement::new);

    private static final StreamCodec<RegistryFriendlyByteBuf, StageRequirement> REQUIREMENT = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StageRequirement::stage,
            ITEM.apply(ByteBufCodecs.list()), StageRequirement::items,
            ByteBufCodecs.VAR_INT, StageRequirement::energy,
            ByteBufCodecs.VAR_INT, StageRequirement::duration,
            StageRequirement::new);

    /** Title key of the last research a Decoder gave, empty when none yet. */
    public record DecoderInfo(int containerId, String researchKey) implements CustomPacketPayload {
        public static final Type<DecoderInfo> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "decoder_info"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DecoderInfo> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, DecoderInfo::containerId,
                ByteBufCodecs.STRING_UTF8, DecoderInfo::researchKey,
                DecoderInfo::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** What the Genesis Core asks for the next stage, empty when no stage is left or none is defined. */
    public record CoreRequirement(int containerId, Optional<StageRequirement> requirement) implements CustomPacketPayload {
        public static final Type<CoreRequirement> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "core_requirement"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CoreRequirement> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, CoreRequirement::containerId,
                ByteBufCodecs.optional(REQUIREMENT), CoreRequirement::requirement,
                CoreRequirement::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(DecoderInfo.TYPE, DecoderInfo.CODEC, (payload, context) -> {
            if (context.player().containerMenu instanceof DecoderMenu menu && menu.containerId == payload.containerId()) {
                menu.setLastResearch(payload.researchKey());
            }
        });
        registrar.playToClient(CoreRequirement.TYPE, CoreRequirement.CODEC, (payload, context) -> {
            if (context.player().containerMenu instanceof CoreMenu menu && menu.containerId == payload.containerId()) {
                menu.setRequirement(payload.requirement().orElse(null));
            }
        });
    }

    private MenuNetwork() {
    }
}
