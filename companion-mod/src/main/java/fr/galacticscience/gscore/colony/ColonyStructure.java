package fr.galacticscience.gscore.colony;

import java.util.Arrays;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/**
 * A colony of survivors under a glass dome on the surface of Ysora (see {@link ColonyPiece}). Biomes, spacing and spawn
 * overrides are datapack; the site is chosen here: the flattest of nine places around the middle of the chunk, the floor at the
 * median height of the ground under the dome, the airlock turned towards the easiest way out. A colony is refused (nothing in
 * this region) when the ground under the dome is too rough, or too close to the origin of the world, where the wreck of the
 * Meridian lies; both limits are lifted for {@code /place structure ysora:domed_colony}.
 *
 * <p>The air under the dome does not depend on this class: it depends on the structure being in the tag
 * {@code ysora:breathable_domes} (see {@code OxygenRules}).
 */
public class ColonyStructure extends Structure {
    public static final MapCodec<ColonyStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Codec.INT.optionalFieldOf("min_origin_distance", 0).forGetter(s -> s.minOriginDistance),
            Codec.INT.optionalFieldOf("max_relief", 10).forGetter(s -> s.maxRelief))
            .apply(instance, ColonyStructure::new));

    /** Distance between the centres of the places tried around the middle of the chunk. */
    private static final int SHIFT = 24;
    /** Points of the ground read under a place: a grid of this step, kept inside the radius of the floor. */
    private static final int GRID = 6;

    private final int minOriginDistance;
    private final int maxRelief;

    protected ColonyStructure(StructureSettings settings, int minOriginDistance, int maxRelief) {
        super(settings);
        this.minOriginDistance = minOriginDistance;
        this.maxRelief = maxRelief;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int middleX = chunk.getMiddleBlockX();
        int middleZ = chunk.getMiddleBlockZ();
        // /place structure asks the structure with the server level as height accessor; the generation of the world gives it a
        // chunk. A colony that somebody asks for by hand is placed where it is asked (near the origin, on rough ground).
        boolean byHand = context.heightAccessor() instanceof Level;
        if (!byHand && Math.hypot(middleX, middleZ) < minOriginDistance) {
            return Optional.empty();
        }
        int bestX = 0;
        int bestZ = 0;
        int bestFloor = 0;
        int bestRelief = Integer.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int centerX = middleX + dx * SHIFT;
                int centerZ = middleZ + dz * SHIFT;
                int[] heights = new int[25];
                int count = 0;
                for (int gx = -2; gx <= 2; gx++) {
                    for (int gz = -2; gz <= 2; gz++) {
                        if (Math.hypot(gx, gz) * GRID > ColonyPiece.FLOOR_R + 2) {
                            continue;
                        }
                        heights[count++] = ground(context, centerX + gx * GRID, centerZ + gz * GRID);
                    }
                }
                Arrays.sort(heights, 0, count);
                int relief = heights[count - 1] - heights[0];
                if (relief < bestRelief) {
                    bestRelief = relief;
                    bestX = centerX;
                    bestZ = centerZ;
                    bestFloor = heights[count / 2];
                }
            }
        }
        if (!byHand && bestRelief > maxRelief) {
            return Optional.empty();
        }
        int floorY = Mth.clamp(bestFloor, context.heightAccessor().getMinBuildHeight() + 40,
                context.heightAccessor().getMaxBuildHeight() - ColonyPiece.DOME_R_INT - 12);

        // the airlock turned to the front whose way out meets the floor soonest
        int front = 0;
        int[] path = null;
        int bestCost = Integer.MAX_VALUE;
        int firstFront = context.random().nextInt(4);
        for (int step = 0; step < 4; step++) {
            int each = (firstFront + step) % 4;
            int[] candidate = new int[ColonyPiece.PATH_MAX];
            int length = 0;
            int y = floorY;
            int met = 0;
            int cost = 0;
            for (int v = ColonyPiece.PAD_LAST + 1; v <= ColonyPiece.PAD_LAST + ColonyPiece.PATH_MAX && met < 2; v++) {
                int g = ground(context, bestX + ColonyPiece.FRONTS[each][0] * v, bestZ + ColonyPiece.FRONTS[each][1] * v);
                y = Mth.clamp(g, y - 1, y + 1);
                met = g == y ? met + 1 : 0;
                cost += Math.abs(g - y);
                candidate[length++] = y;
            }
            cost = cost * 4 + length;
            if (cost < bestCost) {
                bestCost = cost;
                front = each;
                path = Arrays.copyOf(candidate, length);
            }
        }
        final int fx = bestX;
        final int fz = bestZ;
        final int ff = floorY;
        final int fFront = front;
        final int[] fPath = path;
        return Optional.of(new GenerationStub(new BlockPos(fx, ff, fz),
                builder -> builder.addPiece(new ColonyPiece(fx, fz, ff, fFront, fPath))));
    }

    /** Height of the top solid block of the ground at this column. */
    private static int ground(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(),
                context.randomState()) - 1;
    }

    /**
     * {@code /place structure} places the pieces but does not record a structure start in the chunks, so the colony would be
     * invisible to {@code getStructureWithPieceAt} (breathable air, spawn overrides). Natural generation runs on a region,
     * not on the server level: only the command path gets the start recorded here.
     */
    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunkPos, PiecesContainer pieces) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        BoundingBox all = pieces.calculateBoundingBox();
        ChunkPos startPos = new ChunkPos(all.getCenter());
        ChunkAccess startChunk = level.getChunk(startPos.x, startPos.z);
        if (startChunk.getStartForStructure(this) == null) {
            startChunk.setStartForStructure(this, new StructureStart(this, startPos, 0, pieces));
            startChunk.setUnsaved(true);
        }
        level.getChunk(chunkPos.x, chunkPos.z).addReferenceForStructure(this, startPos.toLong());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.COLONY.get();
    }
}
