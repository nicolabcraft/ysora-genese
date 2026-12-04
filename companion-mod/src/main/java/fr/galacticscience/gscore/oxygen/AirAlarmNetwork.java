package fr.galacticscience.gscore.oxygen;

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

/**
 * The one packet of the air zone alarm: the server tells a player's client which alert it stands in (the ordinal of
 * {@link AirZones.Alert}: 0 none, 1 oxygen low, 2 air leak, 3 oxygen out). Sent only when it changes; the client keeps it until the next
 * one or until it leaves the game.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class AirAlarmNetwork {
    public record Alert(int level) implements CustomPacketPayload {
        public static final Type<Alert> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "air_alarm"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Alert> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Alert::level, Alert::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Alert.TYPE, Alert.CODEC, (payload, context) -> ClientBridge.airAlarm(payload.level()));
    }

    private AirAlarmNetwork() {
    }
}
