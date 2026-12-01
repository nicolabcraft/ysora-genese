package fr.galacticscience.gscore.terraform;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.levelgen.Heightmap;

/** One pylon operation on one column: biome first, then the surface block. */
final class ColumnTerraformer {
    /** Biome cells are 4x4x4 blocks. A column gets its cells from this far below the surface to this far above. */
    private static final int BIOME_DEPTH_BELOW = 8;
    private static final int BIOME_HEIGHT_ABOVE = 16;
    private static final int BIOSPHERE_STAGE = 3;

    enum Outcome {
        /** The chunk is not loaded, nothing was done and nothing was loaded. */
        SKIPPED,
        UNCHANGED,
        CHANGED
    }

    static Outcome terraform(ServerLevel level, int x, int z, int stage, RandomSource random) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) {
            return Outcome.SKIPPED;
        }
        // ChunkAccess.getHeight already answers with the y of the top block, not the first free one
        int surfaceY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos surface = new BlockPos(x, surfaceY, z);

        Optional<ResourceKey<Biome>> current = chunk.getNoiseBiome(x >> 2, surfaceY >> 2, z >> 2).unwrapKey();
        ResourceKey<Biome> target = TerraformBiomes.target(stage, current, random);
        boolean changed = writeBiome(level, chunk, x, z, surfaceY, target);
        boolean replaced = SurfaceConversion.convert(level, surface, chunk.getBlockState(surface), stage, random);

        if ((changed || replaced) && stage >= BIOSPHERE_STAGE) {
            SurfaceConversion.plant(level, surface, TerraformBiomes.FOREST.equals(target), random);
        }
        return changed || replaced ? Outcome.CHANGED : Outcome.UNCHANGED;
    }

    /** Rewrites the biome cells of the column, saves the chunk and tells the players who see it. */
    @SuppressWarnings("unchecked")
    private static boolean writeBiome(ServerLevel level, LevelChunk chunk, int x, int z, int surfaceY,
                                      ResourceKey<Biome> target) {
        Holder<Biome> biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(target);
        int firstCell = Math.max(level.getMinBuildHeight(), surfaceY - BIOME_DEPTH_BELOW) >> 2;
        int lastCell = Math.min(level.getMaxBuildHeight() - 1, surfaceY + BIOME_HEIGHT_ABOVE) >> 2;
        boolean changed = false;
        for (int cell = firstCell; cell <= lastCell; cell++) {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(cell << 2));
            // the container of a loaded chunk section is always writable, only its declared type is read only
            PalettedContainer<Holder<Biome>> biomes = (PalettedContainer<Holder<Biome>>) section.getBiomes();
            int cellX = (x & 15) >> 2;
            int cellY = cell & 3;
            int cellZ = (z & 15) >> 2;
            if (!biomes.get(cellX, cellY, cellZ).is(target)) {
                biomes.set(cellX, cellY, cellZ, biome);
                changed = true;
            }
        }
        if (changed) {
            chunk.setUnsaved(true);
            level.getChunkSource().chunkMap.resendBiomesForChunks(List.of(chunk));
        }
        return changed;
    }

    private ColumnTerraformer() {
    }
}
