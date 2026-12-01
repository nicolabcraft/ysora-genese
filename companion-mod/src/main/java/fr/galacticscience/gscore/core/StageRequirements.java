package fr.galacticscience.gscore.core;

import java.util.Map;
import java.util.TreeMap;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/** Datapack reload listener holding the requirement of each stage. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class StageRequirements extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final StageRequirements INSTANCE = new StageRequirements();

    private volatile Map<Integer, StageRequirement> byStage = Map.of();

    private StageRequirements() {
        super(new Gson(), "gscore/genesis_stage");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    /** Requirement to reach {@code stage}, or null when none is defined (stage 0, above 6, or missing file). */
    @Nullable
    public static StageRequirement forStage(int stage) {
        return INSTANCE.byStage.get(stage);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<Integer, StageRequirement> loaded = new TreeMap<>();
        new TreeMap<>(files).forEach((id, json) -> StageRequirement.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error("Invalid genesis stage file {}: {}", id, error))
                .ifPresent(requirement -> {
                    if (loaded.put(requirement.stage(), requirement) != null) {
                        LOGGER.warn("Genesis stage {} is defined twice, {} wins", requirement.stage(), id);
                    }
                }));
        byStage = Map.copyOf(loaded);
        LOGGER.info("Loaded {} genesis stage requirements", loaded.size());
    }
}
