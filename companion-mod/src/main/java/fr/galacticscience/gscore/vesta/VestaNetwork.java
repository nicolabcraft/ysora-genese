package fr.galacticscience.gscore.vesta;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.ClientBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The one packet of VESTA: the server tells a player's client which line to speak. The client picks the language and plays it. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class VestaNetwork {
    /** Speak this line. */
    public record Say(String id) implements CustomPacketPayload {
        public static final Type<Say> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "vesta_say"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Say> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Say::id, Say::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Say.TYPE, Say.CODEC, (payload, context) -> ClientBridge.vestaSay(payload.id()));
    }

    private VestaNetwork() {
    }
}
