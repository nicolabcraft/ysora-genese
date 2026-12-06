package fr.galacticscience.gscore.village;

import java.util.Arrays;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * The villages of Ysora, three kinds (field {@code kind}: {@code cavern}, {@code dome} or {@code gallery}) that share this class: a seed drawn
 * from the generation context decides the whole plan (see {@link VillagePiece}); the ground is read here, once, for the few heights the plan
 * needs. A village is refused (nothing in this region) when the ground is too rough or the place too close to the origin of the world, where
 * the wreck of the Meridian lies; both limits are lifted for {@code /place structure}.
 */
public class VillageStructure extends Structure {
    public static final MapCodec<VillageStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Codec.STRING.fieldOf("kind").forGetter(s -> s.kind),
            Codec.INT.optionalFieldOf("min_origin_distance", 0).forGetter(s -> s.minOriginDistance),
            Codec.INT.optionalFieldOf("max_relief", 12).forGetter(s -> s.maxRelief))
            .apply(instance, VillageStructure::new));

    private final String kind;
    private final int minOriginDistance;
    private final int maxRelief;

    protected VillageStructure(StructureSettings settings, String kind, int minOriginDistance, int maxRelief) {
        super(settings);
        this.kind = kind;
        this.minOriginDistance = minOriginDistance;
        this.maxRelief = maxRelief;
    }

    private static int ground(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(),
                context.randomState()) - 1;
    }

    /** Ground heights on a grid over a rectangle (relative to the origin), sorted. */
    private static int[] sample(GenerationContext context, int ox, int oz, int[] b, int step) {
        int[] heights = new int[((b[2] - b[0]) / step + 2) * ((b[3] - b[1]) / step + 2)];
        int n = 0;
        for (int x = b[0]; x <= b[2]; x += step) {
            for (int z = b[1]; z <= b[3]; z += step) {
                heights[n++] = ground(context, ox + x, oz + z);
            }
        }
        int[] out = Arrays.copyOf(heights, n);
        Arrays.sort(out);
        return out;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int ox = chunk.getMiddleBlockX();
        int oz = chunk.getMiddleBlockZ();
        boolean byHand = context.heightAccessor() instanceof Level;
        if (!byHand && Math.hypot(ox, oz) < minOriginDistance) {
            return Optional.empty();
        }
        long seed = context.random().nextLong();
        int minBuild = context.heightAccessor().getMinBuildHeight();
        int pieceKind;
        int surfY;
        int minGround;
        int topY = 0;
        int[] pathStart = null;
        switch (kind) {
            case "cavern" -> {
                pieceKind = VillagePiece.CAVERN;
                CavernVillage.P p = CavernVillage.params(seed);
                int[] b = CavernVillage.bounds(p);
                int[] h = sample(context, ox, oz, b, 8);
                if (!byHand && h[h.length - 1] - h[0] > maxRelief + 8) {
                    return Optional.empty();
                }
                minGround = h[0];
                surfY = h[h.length / 2];
                topY = ground(context, ox + p.shaftX(), oz + p.shaftZ());
                if (CavernVillage.floorY(p, minGround) < minBuild + 8 || topY - CavernVillage.floorY(p, minGround) < 14) {
                    return Optional.empty();
                }
            }
            case "dome" -> {
                pieceKind = VillagePiece.DOME;
                DomeVillage.P p = DomeVillage.params(seed);
                int[] b = DomeVillage.bounds(p);
                int[] h = sample(context, ox, oz, new int[] {-p.r(), -p.r(), p.r(), p.r()}, 6);
                int[] all = sample(context, ox, oz, b, 8);
                if (!byHand && (h[h.length - 1] - h[0] > maxRelief || all[all.length - 1] - all[0] > maxRelief + 6)) {
                    return Optional.empty();
                }
                surfY = Mth.clamp(h[h.length / 2], minBuild + 40, context.heightAccessor().getMaxBuildHeight() - p.r() - 14);
                minGround = h[0];
                pathStart = DomeVillage.pathStart(p);
            }
            default -> {
                pieceKind = VillagePiece.GALLERY;
                GalleryVillage.P p = GalleryVillage.params(seed);
                int[] h = sample(context, ox, oz, new int[] {-p.domeR(), -p.domeR(), p.domeR(), p.domeR()}, 4);
                if (!byHand && h[h.length - 1] - h[0] > maxRelief) {
                    return Optional.empty();
                }
                surfY = Mth.clamp(h[h.length / 2], minBuild + 60, context.heightAccessor().getMaxBuildHeight() - p.domeR() - 14);
                int[] g = sample(context, ox, oz, GalleryVillage.bounds(p), 8);
                minGround = g[0];
                if (GalleryVillage.floorY(p, surfY, minGround) < minBuild + 8) {
                    return Optional.empty();
                }
                pathStart = GalleryVillage.pathStart(p);
            }
        }
        int[] path = new int[0];
        int px = 0;
        int pz = 0;
        int pd = 0;
        if (pathStart != null) {
            px = pathStart[0];
            pz = pathStart[1];
            pd = pathStart[2];
            Direction d = VillagePlan.HORIZONTAL[pd];
            int[] candidate = new int[16];
            int length = 0;
            int y = surfY;
            int met = 0;
            for (int i = 0; i < 16 && met < 2; i++) {
                int g = ground(context, ox + px + d.getStepX() * i, oz + pz + d.getStepZ() * i);
                y = Mth.clamp(g, y - 1, y + 1);
                met = g == y ? met + 1 : 0;
                candidate[length++] = y;
            }
            path = Arrays.copyOf(candidate, length);
        }
        final int fKind = pieceKind;
        final int fSurf = surfY;
        final int fMin = minGround;
        final int fTop = topY;
        final int[] fPath = path;
        final int fpx = px;
        final int fpz = pz;
        final int fpd = pd;
        final int fox = ox;
        final int foz = oz;
        final long fseed = seed;
        return Optional.of(new GenerationStub(new BlockPos(ox, surfY, oz),
                builder -> builder.addPiece(new VillagePiece(fKind, fox, foz, fseed, fSurf, fMin, fTop, fPath, fpx, fpz, fpd))));
    }

    /** {@code /place structure} does not record a structure start in the chunks: the village would be invisible to the air rule. */
    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox box,
                           ChunkPos chunkPos, PiecesContainer pieces) {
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
        return ModStructures.VILLAGE.get();
    }
}
