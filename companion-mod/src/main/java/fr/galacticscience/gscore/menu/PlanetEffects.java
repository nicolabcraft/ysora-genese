package fr.galacticscience.gscore.menu;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.gate.GateConfig;
import fr.galacticscience.gscore.oxygen.OxygenConfig;
import fr.galacticscience.gscore.silence.SilenceConfig;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.server.MinecraftServer;

/**
 * What the planet stage does right now, as small numbers for the "Effects" tab of the Genesis Core. They are worked out on the
 * server because the rules are server config, and the client only picks the words. Every effect has a code: 0 is the
 * dead-world side, higher is the living side.
 */
public final class PlanetEffects {
    public static final int RAIN = 0;
    public static final int WATER = 1;
    public static final int FAUNA = 2;
    public static final int STORMS = 3;
    public static final int AIR = 4;
    public static final int GATES = 5;
    public static final int COUNT = 6;

    private static final int HYDROSPHERE = 2;
    private static final int BIOSPHERE = 3;
    private static final int MAGNETOSPHERE = 4;

    /**
     * Code of {@code effect} at {@code stage}. Rain 1 possible, water 1 stable, fauna 1 allowed, storms 1 over, air 1 in the
     * green zones and 2 everywhere, gates 1 for some of the destinations and 2 for all of them.
     */
    public static int code(int effect, int stage, MinecraftServer server) {
        return switch (effect) {
            case RAIN -> !GsConfig.NO_RAIN_BEFORE_HYDROSPHERE.get() || stage >= HYDROSPHERE ? 1 : 0;
            case WATER -> !GsConfig.BUCKET_EVAPORATION.get() || stage >= HYDROSPHERE ? 1 : 0;
            case FAUNA -> !GsConfig.NO_ANIMALS_BEFORE_BIOSPHERE.get() || stage >= BIOSPHERE ? 1 : 0;
            case STORMS -> stormsOver(stage, server) ? 1 : 0;
            case AIR -> stage >= OxygenConfig.AIR_STAGE_EVERYWHERE.get() ? 2 : stage >= OxygenConfig.AIR_STAGE_TERRAFORMED.get() ? 1 : 0;
            case GATES -> gates(stage);
            default -> 0;
        };
    }

    private static boolean stormsOver(int stage, MinecraftServer server) {
        return !GsConfig.SOLAR_STORMS.get() || stage >= MAGNETOSPHERE
                || PlanetState.get(server).isStarRekindled() && SilenceConfig.REKINDLED_STOPS_STORMS.get();
    }

    private static int gates(int stage) {
        int far = GateConfig.MIN_STAGE.get();
        int mantle = GateConfig.NETHER_MIN_STAGE.get();
        if (stage >= far && stage >= mantle) {
            return 2;
        }
        return stage >= far || stage >= mantle ? 1 : 0;
    }

    private PlanetEffects() {
    }
}
