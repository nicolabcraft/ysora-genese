package fr.galacticscience.gscore.state;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.api.GenesisStage;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/**
 * Grants the {@code gscore:genesis/*} advancements so that quest mods and scripts
 * can react to the planet stage with a plain advancement trigger.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class StageAdvancements {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CRITERION = "reached";

    public static void grantToAll(MinecraftServer server, int stage) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            grantUpTo(player, stage);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            grantUpTo(player, GenesisApi.getStage(player.server));
        }
    }

    private static void grantUpTo(ServerPlayer player, int stage) {
        for (int i = GenesisStage.MIN; i <= stage; i++) {
            grant(player, i);
        }
    }

    private static void grant(ServerPlayer player, int stage) {
        AdvancementHolder holder = player.server.getAdvancements().get(GenesisStage.advancementId(stage));
        if (holder == null) {
            LOGGER.warn("Advancement {} is missing, it cannot be granted", GenesisStage.advancementId(stage));
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        if (!progress.isDone()) {
            player.getAdvancements().award(holder, CRITERION);
        }
    }

    private StageAdvancements() {
    }
}
