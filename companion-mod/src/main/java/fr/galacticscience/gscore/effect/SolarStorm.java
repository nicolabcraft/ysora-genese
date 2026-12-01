package fr.galacticscience.gscore.effect;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.silence.SilenceConfig;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Random solar storms while the planet has no magnetosphere (below stage 4), and never again once the star is rekindled. The storm only
 * exists as a state for now, other mods read it with {@code GenesisApi.isSolarStorm}.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SolarStorm {
    private static final int MAGNETOSPHERE_STAGE = 4;
    private static final int TICKS_PER_MINUTE = 20 * 60;
    private static final int MIN_DURATION = 2 * TICKS_PER_MINUTE;
    private static final int MAX_DURATION = 5 * TICKS_PER_MINUTE;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        PlanetState state = PlanetState.get(server);
        boolean stopped = state.isStarRekindled() && SilenceConfig.REKINDLED_STOPS_STORMS.get();
        boolean allowed = GsConfig.SOLAR_STORMS.get() && state.getStage() < MAGNETOSPHERE_STAGE && !stopped;
        RandomSource random = server.overworld().getRandom();

        if (state.isSolarStorm()) {
            int remaining = allowed ? state.getSolarStormTicks() - 1 : 0;
            state.setSolarStormTicks(remaining);
            if (remaining == 0) {
                announce(server, "message.gscore.solar_storm.end", ChatFormatting.GREEN);
            }
        } else if (allowed && server.getPlayerCount() > 0 && startsNow(random)) {
            state.setSolarStormTicks(MIN_DURATION + random.nextInt(MAX_DURATION - MIN_DURATION + 1));
            announce(server, "message.gscore.solar_storm.start", ChatFormatting.GOLD);
        }
    }

    /** One chance per tick so that a storm starts every configured interval on average. */
    private static boolean startsNow(RandomSource random) {
        return random.nextInt(GsConfig.SOLAR_STORM_AVERAGE_INTERVAL_MINUTES.get() * TICKS_PER_MINUTE) == 0;
    }

    private static void announce(MinecraftServer server, String key, ChatFormatting color) {
        server.getPlayerList().broadcastSystemMessage(Component.translatable(key).withStyle(color), false);
    }

    private SolarStorm() {
    }
}
