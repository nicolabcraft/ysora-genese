package fr.galacticscience.gscore.wreck;

import org.jetbrains.annotations.Nullable;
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
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * The first time a world is created, plans the wreck at the spawn point and moves the world spawn to the cell where players
 * wake up, inside the fuselage. The wake cell, the crash site and the dome are kept in {@link PlanetState} for the intro.
 * The world is marked as dealt with whatever happens, so the wreck never comes back and never lands on an old world.
 *
 * <p>With the intro on, nothing is written into the world yet (see {@link WreckBuilder#buildDeferred}): the crash cinematic would show
 * the wreck standing there before the ship falls, and the dome of the emergency module under the module that comes down on its
 * parachutes. The dome is written by {@link #completeDome} when the module touches the ground in the cinematic; the wreck by
 * {@link #completePending} (the dome first, if it was not yet) when the ship hits the ground, or at the latest when the cinematic ends,
 * its player leaves, another player arrives or the server stops. If the server dies before, the world keeps neither.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class WreckLifecycle {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** The wreck planned and not written yet, null when there is none. Server thread only. */
    @Nullable
    private static WreckBuilder.Pending pending;

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        pending = null;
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
            WreckBuilder.Result result;
            if (GsConfig.INTRO_ENABLED.get()) {
                WreckBuilder.Pending planned = WreckBuilder.buildDeferred(overworld, site, overworld.getSeed());
                result = planned.planned();
                pending = planned;
            } else {
                result = WreckBuilder.build(overworld, site, overworld.getSeed());
            }
            overworld.setDefaultSpawnPos(result.spawn(), result.spawnYaw());
            state.setWreckSites(result.spawn(), result.spawnYaw(), result.crash(), result.crashHeading(), result.domeSpawn());
            server.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
            LOGGER.info("Meridian wreck {} at {} (default spawn was {}): {} blocks, {} barrels {}, capsule {}, wake cell {} (yaw {}), dome spawn {}, crash {}, bay {}",
                    pending != null ? "planned, written at the impact of the intro" : "built", site, vanillaSpawn, result.changed(),
                    result.barrels().size(), result.barrels(), result.capsule(), result.spawn(), result.spawnYaw(), result.domeSpawn(),
                    result.crash(), result.bay());
        } catch (RuntimeException e) {
            pending = null;
            LOGGER.error("The Meridian wreck could not be built, the world keeps its default spawn", e);
        }
    }

    /** True while the dome is planned and not written. */
    public static boolean isDomePending() {
        WreckBuilder.Pending waiting = pending;
        return waiting != null && waiting.isDomePending();
    }

    /**
     * Writes the emergency module (dome, airlock, way out) when it is still waiting: the module of the cinematic has touched the
     * ground. The wreck stays planned. Returns true when it wrote the dome.
     */
    public static boolean completeDome(MinecraftServer server) {
        WreckBuilder.Pending waiting = pending;
        if (waiting == null || !waiting.isDomePending()) {
            return false;
        }
        try {
            WreckBuilder.Result result = waiting.completeDome();
            PlanetState.get(server).setWreckSites(result.spawn(), result.spawnYaw(), result.crash(), result.crashHeading(), result.domeSpawn());
            LOGGER.info("Meridian dome written: dome spawn {}, bay {}", result.domeSpawn(), result.bay());
            return true;
        } catch (RuntimeException e) {
            LOGGER.error("The Meridian dome could not be written", e);
            return false;
        }
    }

    /** True while the wreck is planned and not written. */
    public static boolean isPending() {
        return pending != null;
    }

    /**
     * Writes the wreck when it is still waiting, and keeps the final wake cell (checked on the real blocks) in {@link PlanetState}.
     * Does nothing when there is no pending wreck. Returns true when it wrote it.
     */
    public static boolean completePending(MinecraftServer server) {
        WreckBuilder.Pending waiting = pending;
        if (waiting == null) {
            return false;
        }
        completeDome(server);
        pending = null;
        try {
            WreckBuilder.Result result = waiting.complete();
            PlanetState.get(server).setWreckSites(result.spawn(), result.spawnYaw(), result.crash(), result.crashHeading(), result.domeSpawn());
            LOGGER.info("Meridian wreck written: {} blocks, wake cell {}", result.changed(), result.spawn());
            return true;
        } catch (RuntimeException e) {
            LOGGER.error("The Meridian wreck could not be written", e);
            return false;
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        completePending(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        pending = null;
    }

    private WreckLifecycle() {
    }
}
