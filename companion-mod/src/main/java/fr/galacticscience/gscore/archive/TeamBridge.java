package fr.galacticscience.gscore.archive;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.fml.ModList;

/**
 * Soft link to FTB Teams, by reflection so that the mod neither needs it nor is compiled against it. It only answers one
 * question: which team id does a player belong to. Any failure means "no team", never an error.
 */
final class TeamBridge {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean resolved;
    private static Method api;
    private static Method isManagerLoaded;
    private static Method getManager;
    private static Method getTeamForPlayerId;
    private static Method teamId;

    /** The id of the team of {@code player}, or {@code player} itself when there is no team to speak of. */
    static UUID teamOf(UUID player) {
        if (!ArchiveConfig.SHARE_RESEARCH_IN_TEAM.get() || !ModList.get().isLoaded("ftbteams")) {
            return player;
        }
        try {
            resolve();
            if (api == null) {
                return player;
            }
            Object apiObject = api.invoke(null);
            if (!(Boolean) isManagerLoaded.invoke(apiObject)) {
                return player;
            }
            Object manager = getManager.invoke(apiObject);
            Optional<?> team = (Optional<?>) getTeamForPlayerId.invoke(manager, player);
            return team.isPresent() ? (UUID) teamId.invoke(team.get()) : player;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            LOGGER.warn("FTB Teams could not be queried, research stays per player: {}", failure.toString());
            return player;
        }
    }

    private static synchronized void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        try {
            Class<?> apiClass = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI");
            Class<?> apiInterface = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI$API");
            Class<?> managerClass = Class.forName("dev.ftb.mods.ftbteams.api.TeamManager");
            Class<?> teamClass = Class.forName("dev.ftb.mods.ftbteams.api.Team");
            api = apiClass.getMethod("api");
            isManagerLoaded = apiInterface.getMethod("isManagerLoaded");
            getManager = apiInterface.getMethod("getManager");
            getTeamForPlayerId = managerClass.getMethod("getTeamForPlayerID", UUID.class);
            teamId = teamClass.getMethod("getId");
            LOGGER.info("FTB Teams found: research is shared inside teams");
        } catch (ReflectiveOperationException | LinkageError failure) {
            api = null;
            LOGGER.warn("FTB Teams is installed but its API is not the expected one, research stays per player: {}", failure.toString());
        }
    }

    private TeamBridge() {
    }
}
