package fr.galacticscience.gscore.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import fr.galacticscience.gscore.GsCore;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import fr.galacticscience.gscore.terraform.TerraformBiomes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Ring 3, the stellar dawn. The day cycle advances {@code dayLengthMultiplier} times slower while it is day, and the crops
 * in the terraformed biomes around the players, and in the chunks kept loaded by a forceload, get extra random ticks.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class DawnEffects {
    private static final int CROP_INTERVAL = 4;
    /** Vanilla gives 3 random ticks per tick to each 16 x 16 x 16 section: per column of a chunk that is 3 / 4096 of a block. */
    private static final double RANDOM_TICKS_PER_BLOCK = 3.0 / 4096.0;

    /** Share of a tick of the day cycle that has been held back and not yet given back. */
    private static double heldBack;

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        slowDay(level);
        double bonus = StellarEngine.cropBonus();
        if (bonus > 0 && level.getGameTime() % CROP_INTERVAL == 0) {
            growCrops(level, bonus);
        }
    }

    /**
     * Vanilla has already moved the clock by one tick. During the day, a fraction (1 - 1/multiplier) of the ticks is given
     * back, so the clock only moves 1/multiplier tick per tick. The clients keep their own clock and are corrected by the
     * server every second, which is a fraction of a degree of sun.
     */
    private static void slowDay(ServerLevel level) {
        double multiplier = StellarEngine.dayLengthMultiplier();
        if (multiplier <= 1.0 || !level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) || !level.isDay()) {
            heldBack = 0;
            return;
        }
        heldBack += 1.0 - 1.0 / multiplier;
        if (heldBack >= 1.0) {
            heldBack -= 1.0;
            level.setDayTime(level.getDayTime() - 1);
        }
    }

    private static void growCrops(ServerLevel level, double bonus) {
        RandomSource random = level.random;
        int radius = EngineConfig.CROP_RADIUS_CHUNKS.get();
        // chunks around the players, and the chunks kept loaded by a forceload (the farms of a chunk loader)
        LongSet chunks = new LongOpenHashSet(level.getForcedChunks());
        for (ServerPlayer player : level.players()) {
            ChunkPos center = player.chunkPosition();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    chunks.add(ChunkPos.asLong(center.x + dx, center.z + dz));
                }
            }
        }
        // the expected number of extra ticks on the top block of a column, per chunk, over CROP_INTERVAL game ticks
        double expected = 256 * RANDOM_TICKS_PER_BLOCK * bonus * CROP_INTERVAL;
        for (long packed : chunks) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(packed), ChunkPos.getZ(packed));
            if (chunk == null) {
                continue;
            }
            int attempts = (int) expected + (random.nextDouble() < expected - (int) expected ? 1 : 0);
            for (int i = 0; i < attempts; i++) {
                tickColumn(level, chunk, random);
            }
        }
    }

    private static void tickColumn(ServerLevel level, LevelChunk chunk, RandomSource random) {
        int x = chunk.getPos().getMinBlockX() + random.nextInt(16);
        int z = chunk.getPos().getMinBlockZ() + random.nextInt(16);
        int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        // crops do not block motion: the plant is on the block the heightmap points at, or just above it
        for (int y = top + 1; y >= top; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = chunk.getBlockState(pos);
            if (state.is(BlockTags.CROPS)) {
                if (state.isRandomlyTicking() && isTerraformed(level.getBiome(pos))) {
                    state.randomTick(level, pos, random);
                }
                return;
            }
        }
    }

    private static boolean isTerraformed(Holder<Biome> biome) {
        return biome.is(TerraformBiomes.STEPPE) || biome.is(TerraformBiomes.MEADOW) || biome.is(TerraformBiomes.FOREST);
    }

    private DawnEffects() {
    }
}
