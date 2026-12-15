package fr.galacticscience.gscore.suit;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The button of the inventory screen asks the server to open the space equipment page. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SuitNetwork {
    /** Client to server: open the space equipment page. */
    public record OpenPage() implements CustomPacketPayload {
        public static final Type<OpenPage> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "open_space_equipment"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenPage> CODEC = StreamCodec.unit(new OpenPage());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(OpenPage.TYPE, OpenPage.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                open(player);
            }
        });
    }

    /** Opens the page for the player, whose tanks the menu edits directly. */
    public static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> new SuitMenu(id, inventory, new SuitMenu.TankContainer(player)),
                Component.translatable("gscore.menu.suit.title")));
    }

    private SuitNetwork() {
    }
}
