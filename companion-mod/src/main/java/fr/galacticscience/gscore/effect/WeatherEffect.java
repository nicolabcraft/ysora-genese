package fr.galacticscience.gscore.effect;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Below stage 2 the overworld has no water cycle: rain and thunder are forced to clear weather. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class WeatherEffect {
    private static final int HYDROSPHERE_STAGE = 2;
    private static final int CLEAR_WEATHER_TICKS = 6000;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        if (!overworld.getLevelData().isRaining() && !overworld.getLevelData().isThundering()) {
            return;
        }
        if (GsConfig.NO_RAIN_BEFORE_HYDROSPHERE.get() && GenesisApi.getStage(server) < HYDROSPHERE_STAGE) {
            overworld.setWeatherParameters(CLEAR_WEATHER_TICKS, 0, false, false);
        }
    }

    private WeatherEffect() {
    }
}
