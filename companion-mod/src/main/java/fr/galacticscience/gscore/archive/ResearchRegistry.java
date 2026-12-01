package fr.galacticscience.gscore.archive;

import java.util.Collection;
import java.util.List;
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

/** Datapack reload listener holding every research ({@code data/<namespace>/gscore/research/<path>.json}). */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class ResearchRegistry extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResearchRegistry INSTANCE = new ResearchRegistry();

    private volatile Map<ResourceLocation, ResearchDefinition> byId = Map.of();

    private ResearchRegistry() {
        super(new Gson(), "gscore/research");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    @Nullable
    public static ResearchDefinition get(ResourceLocation id) {
        return INSTANCE.byId.get(id);
    }

    public static Collection<ResearchDefinition> all() {
        return INSTANCE.byId.values();
    }

    public static List<ResourceLocation> ids() {
        return List.copyOf(INSTANCE.byId.keySet());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, ResearchDefinition> loaded = new TreeMap<>();
        new TreeMap<>(files).forEach((id, json) -> ResearchDefinition.Body.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error("Invalid research file {}: {}", id, error))
                .ifPresent(body -> loaded.put(id, new ResearchDefinition(id, body.minStage(), body.requires()))));
        loaded.values().forEach(definition -> definition.requires().stream()
                .filter(required -> !loaded.containsKey(required))
                .forEach(required -> LOGGER.warn("Research {} requires {}, which is not defined: it can never be learned",
                        definition.id(), required)));
        byId = Map.copyOf(loaded);
        LOGGER.info("Loaded {} research", loaded.size());
    }
}
