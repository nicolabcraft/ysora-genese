package fr.galacticscience.gscore.wreck;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * The first time a world is created, builds the wreck at the spawn point and moves the world spawn to the cell where players
 * wake up, inside the fuselage. The wake cell, the crash site and the dome are kept in {@link PlanetState} for the intro.
 * The world is marked as dealt with whatever happens, so the wreck never comes back and never lands on an old world.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class WreckLifecycle {
    private static final Logger LOGGER = LogUtils.getLogger();

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        PlanetState state = PlanetState.get(server);
        if (state.isWreckDone()) {
            return;
        }
        state.setWreckDone(true);
        ServerLevel overworld = server.overworld();
        if (!GsConfig.WRECK_ENABLED.get() || overworld.getGameTime() != 0) {
            return;
        }
        try {
            BlockPos vanillaSpawn = overworld.getSharedSpawnPos();
            BlockPos site = WreckBuilder.findSite(overworld, vanillaSpawn);
            WreckBuilder.Result result = WreckBuilder.build(overworld, site, overworld.getSeed());
            overworld.setDefaultSpawnPos(result.spawn(), result.spawnYaw());
            state.setWreckSites(result.spawn(), result.spawnYaw(), result.crash(), result.crashHeading(), result.domeSpawn());
            server.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
            LOGGER.info("Meridian wreck built at {} (default spawn was {}): {} blocks, {} barrels {}, capsule {}, wake cell {} (yaw {}), dome spawn {}, crash {}, bay {}",
                    site, vanillaSpawn, result.changed(), result.barrels().size(), result.barrels(), result.capsule(),
                    result.spawn(), result.spawnYaw(), result.domeSpawn(), result.crash(), result.bay());
        } catch (RuntimeException e) {
            LOGGER.error("The Meridian wreck could not be built, the world keeps its default spawn", e);
        }
    }

    private WreckLifecycle() {
    }
}
