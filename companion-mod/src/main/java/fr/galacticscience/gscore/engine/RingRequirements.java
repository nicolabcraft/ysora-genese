package fr.galacticscience.gscore.engine;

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

/** Datapack reload listener holding the requirement of each ring of the Stellar Engine. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class RingRequirements extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final RingRequirements INSTANCE = new RingRequirements();

    private volatile Map<Integer, RingRequirement> byRing = Map.of();

    private RingRequirements() {
        super(new Gson(), "gscore/stellar_ring");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    /** Requirement to activate {@code ring}, or null when none is defined (outside 1 to 5, or missing file). */
    @Nullable
    public static RingRequirement forRing(int ring) {
        return INSTANCE.byRing.get(ring);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<Integer, RingRequirement> loaded = new TreeMap<>();
        new TreeMap<>(files).forEach((id, json) -> RingRequirement.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error("Invalid stellar ring file {}: {}", id, error))
                .ifPresent(requirement -> {
                    if (loaded.put(requirement.ring(), requirement) != null) {
                        LOGGER.warn("Stellar ring {} is defined twice, {} wins", requirement.ring(), id);
                    }
                }));
        byRing = Map.copyOf(loaded);
        LOGGER.info("Loaded {} stellar ring requirements", loaded.size());
    }
}
