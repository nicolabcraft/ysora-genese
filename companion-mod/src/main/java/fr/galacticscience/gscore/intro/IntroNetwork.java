package fr.galacticscience.gscore.intro;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.ClientBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The four packets of the intro: the server starts the cinematic on one client, the client says when the module of the ship touches
 * down (the dome is written then), when the ship hits the ground (the wreck is written then) and when it is over (or skipped).
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class IntroNetwork {
    /**
     * Play the crash cinematic.
     *
     * @param crash   where the Meridian hits the ground
     * @param heading the way it flies, as a Minecraft yaw in degrees
     * @param wake    where the player wakes up (feet)
     * @param wakeYaw the way the player looks when waking up
     * @param hasDome true when the world has an emergency module (dome): the ship then drops it during the fall
     * @param dome    feet cell on the floor of the dome, where the module lands (ignored without a dome)
     */
    public record Start(BlockPos crash, float heading, BlockPos wake, float wakeYaw, boolean hasDome, BlockPos dome) implements CustomPacketPayload {
        public static final Type<Start> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "intro_start"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Start> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Start::crash,
                ByteBufCodecs.FLOAT, Start::heading,
                BlockPos.STREAM_CODEC, Start::wake,
                ByteBufCodecs.FLOAT, Start::wakeYaw,
                ByteBufCodecs.BOOL, Start::hasDome,
                BlockPos.STREAM_CODEC, Start::dome,
                Start::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The module dropped by the ship touches the ground in the cinematic (or the cinematic was skipped past that moment): the server writes the dome. */
    public record ModuleLanded() implements CustomPacketPayload {
        public static final Type<ModuleLanded> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "intro_module_landed"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ModuleLanded> CODEC = StreamCodec.unit(new ModuleLanded());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The ship hit the ground in the cinematic, or the cinematic was skipped past that moment: the server writes the wreck. */
    public record Impact() implements CustomPacketPayload {
        public static final Type<Impact> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "intro_impact"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Impact> CODEC = StreamCodec.unit(new Impact());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The cinematic is over, skipped or switched off on this client: the player is free again. */
    public record Done() implements CustomPacketPayload {
        public static final Type<Done> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "intro_done"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Done> CODEC = StreamCodec.unit(new Done());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Start.TYPE, Start.CODEC,
                (payload, context) -> ClientBridge.introStart(payload.crash(), payload.heading(), payload.wake(), payload.wakeYaw(),
                        payload.hasDome() ? payload.dome() : null));
        registrar.playToServer(ModuleLanded.TYPE, ModuleLanded.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                IntroSequence.onClientModuleLanded(player);
            }
        });
        registrar.playToServer(Impact.TYPE, Impact.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                IntroSequence.onClientImpact(player);
            }
        });
        registrar.playToServer(Done.TYPE, Done.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                IntroSequence.onClientDone(player);
            }
        });
    }

    private IntroNetwork() {
    }
}
