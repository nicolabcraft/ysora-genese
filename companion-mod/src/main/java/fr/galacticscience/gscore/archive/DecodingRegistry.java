package fr.galacticscience.gscore.archive;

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
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/** Datapack reload listener holding the decodings ({@code data/<namespace>/gscore/decoding/<id>.json}). */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class DecodingRegistry extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final DecodingRegistry INSTANCE = new DecodingRegistry();

    private volatile Map<ResourceLocation, DecodingEntry> byId = Map.of();

    private DecodingRegistry() {
        super(new Gson(), "gscore/decoding");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    /** The first decoding (by id) that accepts {@code stack}, null when none does. */
    @Nullable
    public static DecodingEntry find(ItemStack stack) {
        for (DecodingEntry entry : INSTANCE.byId.values()) {
            if (entry.matches(stack)) {
                return entry;
            }
        }
        return null;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, DecodingEntry> loaded = new TreeMap<>();
        new TreeMap<>(files).forEach((id, json) -> DecodingEntry.Body.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error("Invalid decoding file {}: {}", id, error))
                .ifPresent(body -> loaded.put(id, new DecodingEntry(id, body.input(), body.count(), body.energy(),
                        body.duration(), body.research(), body.outputs()))));
        byId = Map.copyOf(loaded);
        LOGGER.info("Loaded {} decodings", loaded.size());
    }
}
