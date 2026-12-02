package fr.galacticscience.gscore.oxygen;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.api.GenesisStageChangedEvent;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Data condition {@code {"type": "gscore:stage_at_least", "stage": 2}} for recipes and other datapack files: true once
 * the planet has reached the stage. Conditions are read when the data loads, so the server reloads its data when the
 * planet crosses a stage that a loaded condition asks for (and once at start, for worlds already past it).
 */
public record StageCondition(int stage) implements ICondition {
    public static final MapCodec<StageCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            com.mojang.serialization.Codec.intRange(0, 6).fieldOf("stage").forGetter(StageCondition::stage)
    ).apply(instance, StageCondition::new));

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.CONDITION_SERIALIZERS, GsCore.MOD_ID);
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Stages that conditions loaded so far asked for. */
    private static final Set<Integer> USED = ConcurrentHashMap.newKeySet();

    public static void register(IEventBus modBus) {
        CONDITIONS.register("stage_at_least", () -> CODEC);
        CONDITIONS.register(modBus);
    }

    @Override
    public boolean test(IContext context) {
        USED.add(stage);
        return GenesisApi.getStageUnsafe() >= stage;
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }

    private static void reload(MinecraftServer server, String why) {
        LOGGER.info("Reloading data: {}", why);
        server.execute(() -> server.reloadResources(server.getPackRepository().getSelectedIds()).exceptionally(error -> {
            LOGGER.error("The data reload after a stage change failed", error);
            return null;
        }));
    }

    /** Reloads the data when the stage change flips a loaded condition. */
    @EventBusSubscriber(modid = GsCore.MOD_ID)
    public static final class Reloader {
        @SubscribeEvent
        public static void onStageChanged(GenesisStageChangedEvent event) {
            for (int used : USED) {
                if ((event.getOldStage() >= used) != (event.getNewStage() >= used)) {
                    reload(event.getServer(), "stage " + event.getOldStage() + " -> " + event.getNewStage());
                    return;
                }
            }
        }

        @SubscribeEvent
        public static void onServerStarted(ServerStartedEvent event) {
            // The planet state is only readable once the world is loaded, after the first data load: a world that
            // already is past a stage a condition asks for needs one more load.
            int stage = GenesisApi.getStage(event.getServer());
            if (USED.stream().anyMatch(used -> used > 0 && stage >= used)) {
                reload(event.getServer(), "the world starts at stage " + stage);
            }
        }

        private Reloader() {
        }
    }
}
