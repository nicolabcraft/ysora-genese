package fr.galacticscience.gscore.engine;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The advancements of the end game. {@code gscore:endgame/stellar_ring_1} to {@code _5} follow the rings activated, like
 * the stage advancements follow the stage (granted up to the ring, taken back above it, at login for those who were away).
 * {@code gscore:endgame/silence} is granted when a player enters the dimension of the Silence.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class EngineAdvancements {
    public static final ResourceLocation SILENCE = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "endgame/silence");

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String RING_CRITERION = "reached";
    private static final String SILENCE_CRITERION = "entered";

    public static ResourceLocation ringId(int ring) {
        return ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "endgame/stellar_ring_" + ring);
    }

    public static void syncAll(MinecraftServer server, int rings) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player, rings);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player, PlanetState.get(player.server).getEngineRings());
        }
    }

    /** Grants the advancement of entering the Silence. */
    public static void grantSilence(ServerPlayer player) {
        AdvancementHolder holder = player.server.getAdvancements().get(SILENCE);
        if (holder == null) {
            LOGGER.warn("Advancement {} is missing, it cannot be granted", SILENCE);
        } else if (!player.getAdvancements().getOrStartProgress(holder).isDone()) {
            player.getAdvancements().award(holder, SILENCE_CRITERION);
        }
    }

    private static void sync(ServerPlayer player, int rings) {
        for (int ring = 1; ring <= EngineStructure.RING_COUNT; ring++) {
            AdvancementHolder holder = player.server.getAdvancements().get(ringId(ring));
            if (holder == null) {
                LOGGER.warn("Advancement {} is missing, it cannot be granted", ringId(ring));
            } else if (ring <= rings) {
                if (!player.getAdvancements().getOrStartProgress(holder).isDone()) {
                    player.getAdvancements().award(holder, RING_CRITERION);
                }
            } else if (player.getAdvancements().getOrStartProgress(holder).hasProgress()) {
                player.getAdvancements().revoke(holder, RING_CRITERION);
            }
        }
    }

    private EngineAdvancements() {
    }
}
