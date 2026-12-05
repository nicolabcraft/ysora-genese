package fr.galacticscience.gscore.worldgen;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The zone where players start: no structure is generated there unless it is in the tag {@code ysora:allowed_near_spawn}.
 *
 * <p>The question is asked by {@code mixin.ChunkGeneratorMixin} each time the generator is about to create a structure start, for
 * the structures of every mod (dungeons, fortresses, vaults and their bosses), on the worldgen threads. It only reads: the world
 * spawn live from the level data, and a snapshot of the wreck sites refreshed on the server thread.
 *
 * <p>Villages (tag {@code ysora:villages_near_spawn}: vanilla and mod villages) are not refused in the zone but only within
 * {@code [spawnZone] villageMinDistance} blocks (50 by default) of the centres, so that none is stuck to the landing site.
 *
 * <p>Centres: the world spawn (inside the wreck once it is built, so the zone follows {@code /setworldspawn}), the cell where
 * players wake up, the impact point and the emergency dome. A world that is not initialised yet (its first chunk is generated
 * while the spawn is being searched) refuses everything that is not allowed, since the spawn is not known.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SpawnZone {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Structures that may start inside the zone (the tag lives in the {@code ysora} namespace like the structures). */
    public static final TagKey<Structure> ALLOWED = TagKey.create(
            Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("ysora", "allowed_near_spawn"));

    /** Villages that may start in the zone, but not closer than {@code villageMinDistance} to the centres. */
    public static final TagKey<Structure> VILLAGES = TagKey.create(
            Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("ysora", "villages_near_spawn"));

    private static final int DEFAULT_RADIUS = 256;
    private static final int DEFAULT_VILLAGE_DISTANCE = 50;
    private static final int REFRESH_TICKS = 20;
    /**
     * Extra radius while the wreck site is being searched: the search reads heights up to 384 blocks from the vanilla spawn, which
     * generates chunks before the world spawn moves into the wreck, so the zone of the final spawn does not exist yet.
     */
    private static final int SEARCH_MARGIN = 400;

    /** The overworld of the running server, null between two servers. Written on the server thread, read on the worldgen threads. */
    @Nullable
    private static volatile ServerLevel overworld;
    /** Packed block positions of the wake cell, the impact point and the dome. Replaced as a whole. */
    private static volatile long[] sites = new long[0];
    /** True from the start of a brand new world until {@code WreckLifecycle} has chosen the site. */
    private static volatile boolean searching;

    private static final Map<String, AtomicInteger> REFUSED = new ConcurrentHashMap<>();

    /** True when the generator must not start this structure on this chunk (a village: within the minimum distance). Worldgen threads. */
    public static boolean blocks(ChunkGenerator generator, Holder<Structure> structure, ChunkPos chunk) {
        int radius = radius();
        if (radius <= 0 || structure.is(ALLOWED)) {
            return false;
        }
        if (structure.is(VILLAGES)) {
            radius = villageDistance();
            if (radius <= 0) {
                return false;
            }
        }
        ServerLevel level = overworld;
        boolean refused = level == null || inZone(level, generator, chunk, radius);
        if (refused) {
            String id = structure.unwrapKey().map(key -> key.location().toString()).orElse("unknown");
            REFUSED.computeIfAbsent(id, key -> new AtomicInteger()).incrementAndGet();
        }
        return refused;
    }

    private static boolean inZone(ServerLevel level, ChunkGenerator generator, ChunkPos chunk, int radius) {
        if (level.getChunkSource().getGenerator() != generator) {
            return false;
        }
        ServerLevelData data = level.getServer().getWorldData().overworldData();
        if (!data.isInitialized()) {
            return true;
        }
        double x = chunk.getMiddleBlockX();
        double z = chunk.getMiddleBlockZ();
        double reach = searching ? radius + SEARCH_MARGIN : radius;
        double limit = reach * reach;
        BlockPos spawn = data.getSpawnPos();
        if (near(spawn.getX(), spawn.getZ(), x, z, limit)) {
            return true;
        }
        for (long packed : sites) {
            BlockPos site = BlockPos.of(packed);
            if (near(site.getX(), site.getZ(), x, z, limit)) {
                return true;
            }
        }
        return false;
    }

    private static boolean near(double cx, double cz, double x, double z, double limit) {
        double dx = cx - x;
        double dz = cz - z;
        return dx * dx + dz * dz <= limit;
    }

    private static int radius() {
        return GsConfig.SPEC.isLoaded() ? GsConfig.SPAWN_SAFE_RADIUS.get() : DEFAULT_RADIUS;
    }

    private static int villageDistance() {
        return GsConfig.SPEC.isLoaded() ? GsConfig.SPAWN_VILLAGE_DISTANCE.get() : DEFAULT_VILLAGE_DISTANCE;
    }

    /** Server thread: copies the wreck sites of the planet state. */
    private static void refresh(MinecraftServer server) {
        PlanetState state = PlanetState.get(server);
        BlockPos[] all = {state.getWakePos(), state.getCrashPos(), state.getDomePos()};
        long[] packed = new long[all.length];
        int n = 0;
        for (BlockPos pos : all) {
            if (pos != null) {
                packed[n++] = pos.asLong();
            }
        }
        sites = Arrays.copyOf(packed, n);
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            overworld = level;
        }
    }

    /** Runs before {@code WreckLifecycle}: a world that has never been played is about to search the site of the wreck. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerStartedFirst(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        overworld = level;
        searching = level.getGameTime() == 0 && !PlanetState.get(event.getServer()).isWreckDone();
        refresh(event.getServer());
    }

    /** Runs after {@code WreckLifecycle}: the spawn is where it will stay, the zone is the real one. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerStartedLast(ServerStartedEvent event) {
        searching = false;
        refresh(event.getServer());
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % REFRESH_TICKS == 0) {
            refresh(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        MinecraftServer server = event.getEntity().getServer();
        if (server != null) {
            refresh(server);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        if (!REFUSED.isEmpty()) {
            StringBuilder out = new StringBuilder();
            int total = 0;
            for (Map.Entry<String, AtomicInteger> entry : new TreeMap<>(REFUSED).entrySet()) {
                total += entry.getValue().get();
                out.append(' ').append(entry.getKey()).append('=').append(entry.getValue().get());
            }
            LOGGER.info("[GS-SPAWNZONE] {} structure starts refused around the spawn:{}", total, out);
        }
        REFUSED.clear();
        overworld = null;
        searching = false;
        sites = new long[0];
    }

    private SpawnZone() {
    }
}
