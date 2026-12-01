package fr.galacticscience.gscore.archive;

import java.util.Optional;

import com.mojang.serialization.MapCodec;

import fr.galacticscience.gscore.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A ruin of the Architects, half sunk in the ground. The biomes, the spacing and the generation step are datapack
 * ({@code worldgen/structure/architect_ruin.json}, {@code structure_set/architect_ruins.json} and the biome tag
 * {@code gscore:has_architect_ruin}); the room itself is drawn by {@link RuinLayout}.
 */
public class ArchitectRuinStructure extends Structure {
    public static final MapCodec<ArchitectRuinStructure> CODEC = simpleCodec(ArchitectRuinStructure::new);
    /** The floor lies this many blocks under the lowest surface found around the middle of the chunk. */
    private static final int DEPTH = 3;
    private static final int[][] SAMPLES = {{0, 0}, {-8, -8}, {8, -8}, {-8, 8}, {8, 8}};

    protected ArchitectRuinStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int lowest = Integer.MAX_VALUE;
        for (int[] sample : SAMPLES) {
            lowest = Math.min(lowest, context.chunkGenerator().getFirstOccupiedHeight(chunk.getMiddleBlockX() + sample[0],
                    chunk.getMiddleBlockZ() + sample[1], Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(),
                    context.randomState()));
        }
        int floor = Math.max(lowest - DEPTH, context.heightAccessor().getMinBuildHeight() + 16);
        BlockPos origin = new BlockPos(chunk.getMiddleBlockX(), floor, chunk.getMiddleBlockZ());
        Rotation rotation = Rotation.getRandom(context.random());
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new ArchitectRuinPiece(origin, rotation))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.ARCHITECT_RUIN.get();
    }
}
