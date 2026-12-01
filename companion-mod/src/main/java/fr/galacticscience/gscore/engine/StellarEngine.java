package fr.galacticscience.gscore.engine;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * What the Stellar Engine does to the rest of the mod. The engine refreshes the number of rings that really work
 * (activated, structure intact, planet at the required stage) every second; pylons, the day cycle and the others read it
 * here, from the config, without asking the engine.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class StellarEngine {
    /** Rings that work right now. Written by the engine on the server thread, read from anywhere. */
    private static volatile int effectiveRings;

    public static int effectiveRings() {
        return effectiveRings;
    }

    public static void setEffectiveRings(int rings) {
        effectiveRings = rings;
    }

    private static boolean ring(int ring) {
        return effectiveRings >= ring && EngineConfig.SPEC.isLoaded();
    }

    /** Ring 1: maximum radius of a pylon whose base maximum is {@code base}. */
    public static int pylonRadius(int base) {
        if (base <= 0 || !ring(1) || !EngineConfig.PYLON_RANGE.get()) {
            return base;
        }
        return Math.max(base, (int) Math.round(base * EngineConfig.PYLON_RANGE_MULTIPLIER.get()));
    }

    /** Ring 2: ticks between two pylon operations, from a base interval. */
    public static int pylonInterval(int base) {
        if (!ring(2) || !EngineConfig.PYLON_BOOST.get()) {
            return base;
        }
        return Math.max(1, (int) Math.round(base / EngineConfig.PYLON_SPEED_MULTIPLIER.get()));
    }

    /** Ring 2: FE a pylon operation costs, from a base cost. */
    public static int pylonCost(int base) {
        if (!ring(2) || !EngineConfig.PYLON_BOOST.get()) {
            return base;
        }
        return (int) Math.ceil(base * EngineConfig.PYLON_COST_MULTIPLIER.get());
    }

    /** Ring 3: how many times slower the day cycle runs during the day, 1.0 when the effect is off. */
    public static double dayLengthMultiplier() {
        return ring(3) && EngineConfig.STELLAR_DAWN.get() ? EngineConfig.DAY_LENGTH_MULTIPLIER.get() : 1.0;
    }

    /** Ring 3: extra random ticks for crops, as a share of the vanilla rate, 0 when the effect is off. */
    public static double cropBonus() {
        return ring(3) && EngineConfig.DAWN_CROPS.get() ? EngineConfig.CROP_GROWTH_BONUS.get() : 0.0;
    }

    /** Ring 4: FE the engine produces every tick, 0 when the effect is off. */
    public static int energyPerTick() {
        return ring(4) && EngineConfig.ENERGY_OUTPUT.get() ? EngineConfig.ENERGY_PER_TICK.get() : 0;
    }

    /** Ring 5: the Rift is open. */
    public static boolean riftOpen() {
        return ring(5) && EngineConfig.RIFT.get();
    }

    /** Planet stage from which the engine works. */
    public static int minStage() {
        return EngineConfig.SPEC.isLoaded() ? EngineConfig.MIN_STAGE.get() : 6;
    }

    /** True if the planet is far enough along for the engine to place and to work. */
    public static boolean stageReached(MinecraftServer server) {
        return GenesisApi.getStage(server) >= minStage();
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        // until the engine ticks, an engine that is registered is taken at its word
        boolean works = EngineSite.existing(server) != null && stageReached(server);
        effectiveRings = works ? PlanetState.get(server).getEngineRings() : 0;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        effectiveRings = 0;
    }

    private StellarEngine() {
    }
}
