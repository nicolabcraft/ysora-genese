package fr.galacticscience.gscore.silence;

import java.util.List;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.engine.StellarEngine;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * What the death of the Heart of the Silence changes: the star of Ysora is rekindled for good (the first time), the level
 * of the Silence goes up, the advancement is granted to the players of the arena, and VESTA closes the story to the whole
 * server.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SilenceVictory {
    public static final ResourceLocation ENDING = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "endgame/ending");

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ENDING_CRITERION = "completed";
    /** Lines of the final message of VESTA, keys {@code message.gscore.ending.1} to {@code .7}. */
    public static final int ENDING_LINES = 7;
    private static final int LINE_INTERVAL_TICKS = 60;

    /** The next line of the final message to send, -1 when none is being told. */
    private static int endingLine = -1;
    private static int nextLineTick;

    /** The Heart has just died in {@code silence} at the level {@code fightLevel}. */
    public static void onDefeated(ServerLevel silence, int fightLevel) {
        MinecraftServer server = silence.getServer();
        PlanetState state = PlanetState.get(server);
        boolean first = !state.isStarRekindled();

        List<ServerPlayer> credited = SilenceFight.arenaPlayers(silence);
        AdvancementHolder ending = server.getAdvancements().get(ENDING);
        for (ServerPlayer player : credited) {
            if (ending == null) {
                LOGGER.warn("Advancement {} is missing, it cannot be granted", ENDING);
            } else if (!player.getAdvancements().getOrStartProgress(ending).isDone()) {
                player.getAdvancements().award(ending, ENDING_CRITERION);
            }
        }

        state.setStarRekindled(true);
        state.setSilenceLevel(state.getSilenceLevel() + 1);
        StellarEngine.setStarRekindled(true);
        SilenceFight.endFight(server);

        int changed = SilenceArena.build(silence);
        for (int index = 0; index < SilenceArena.LANTERN_COUNT; index++) {
            SilenceArena.setLantern(silence, index, true);
        }
        LOGGER.info("[gscore] Heart of the Silence defeated (fight level {}): starRekindled=true{}, silence level now {}, {} player(s) credited, arena repaired ({} blocks put back)",
                fightLevel, first ? " (first time)" : "", state.getSilenceLevel(), credited.size(), changed);

        if (first) {
            endingLine = 1;
            nextLineTick = server.getTickCount();
        } else {
            server.getPlayerList().broadcastSystemMessage(Component.translatable("message.gscore.silence.victory_again",
                    state.getSilenceLevel()).withStyle(ChatFormatting.AQUA), false);
        }
    }

    /** Sends the lines of the final message, a few seconds apart. */
    public static void tickEnding(MinecraftServer server) {
        if (endingLine < 0 || server.getTickCount() < nextLineTick) {
            return;
        }
        Component prefix = Component.literal("[VESTA] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
        Component line = Component.translatable("message.gscore.ending." + endingLine).withStyle(ChatFormatting.WHITE);
        server.getPlayerList().broadcastSystemMessage(prefix.copy().append(line), false);
        endingLine++;
        nextLineTick = server.getTickCount() + LINE_INTERVAL_TICKS;
        if (endingLine > ENDING_LINES) {
            endingLine = -1;
            LOGGER.info("[gscore] The final message of VESTA has been sent to every player");
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        endingLine = -1;
    }

    private SilenceVictory() {
    }
}
