package fr.galacticscience.gscore.civilization;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * An underground civilization of Ysora: one NBT template buried between {@code min_y} and {@code max_y} (height of the floor
 * of the template), plus, when {@code shaft} is not {@code none}, a ladder shaft from the marker "shaft" of the template up to
 * the surface (see {@link ShaftPiece}). Biomes, spacing and spawn overrides are datapack, like for any structure.
 *
 * <p>Whether the air inside is breathable does not depend on this class: it depends on the structure being in the tag
 * {@code gscore:breathable} (see {@code OxygenRules}).
 */
public class CivilizationStructure extends Structure {
    public static final MapCodec<CivilizationStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template),
            Codec.INT.fieldOf("min_y").forGetter(s -> s.minY),
            Codec.INT.fieldOf("max_y").forGetter(s -> s.maxY),
            Codec.STRING.optionalFieldOf("shaft", "none").forGetter(s -> s.shaft))
            .apply(instance, CivilizationStructure::new));

    /** Rock that must remain between the roof of the template and the surface. */
    private static final int MIN_COVER = 5;
    private static final int[][] SAMPLES = {{0, 0}, {-12, -12}, {12, -12}, {-12, 12}, {12, 12}};

    private final ResourceLocation template;
    private final int minY;
    private final int maxY;
    private final String shaft;

    protected CivilizationStructure(StructureSettings settings, ResourceLocation template, int minY, int maxY, String shaft) {
        super(settings);
        this.template = template;
        this.minY = minY;
        this.maxY = maxY;
        this.shaft = shaft;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        StructureTemplate tpl = context.structureTemplateManager().getOrCreate(template);
        Vec3i size = tpl.getSize();
        Rotation rotation = Rotation.getRandom(context.random());
        ChunkPos chunk = context.chunkPos();

        int surface = Integer.MAX_VALUE;
        for (int[] sample : SAMPLES) {
            surface = Math.min(surface, context.chunkGenerator().getFirstOccupiedHeight(chunk.getMiddleBlockX() + sample[0],
                    chunk.getMiddleBlockZ() + sample[1], Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(),
                    context.randomState()));
        }
        int floor = minY + context.random().nextInt(Math.max(1, maxY - minY + 1));
        floor = Math.max(floor, context.heightAccessor().getMinBuildHeight() + 6);
        if (floor + size.getY() + MIN_COVER > surface) {
            return Optional.empty();
        }

        // centre the rotated footprint on the middle of the chunk
        BlockPos probe = new BlockPos(0, floor, 0);
        BoundingBox box = tpl.getBoundingBox(CivilizationPiece.settings(tpl, rotation), probe);
        BlockPos pos = probe.offset(chunk.getMiddleBlockX() - box.getCenter().getX(), 0,
                chunk.getMiddleBlockZ() - box.getCenter().getZ());

        final int surfaceY = surface;
        return Optional.of(new GenerationStub(pos, builder -> {
            CivilizationPiece piece = new CivilizationPiece(context.structureTemplateManager(), template, pos, rotation);
            builder.addPiece(piece);
            if (!"none".equals(shaft)) {
                BlockPos marker = piece.findMarker("shaft");
                if (marker != null) {
                    int top = context.chunkGenerator().getFirstOccupiedHeight(marker.getX(), marker.getZ(),
                            Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
                    builder.addPiece(new ShaftPiece(marker, Math.max(top, surfaceY), shaft));
                }
            }
        }));
    }

    /**
     * {@code /place structure} places the pieces but does not record a structure start in the chunks, so the structure would
     * be invisible to {@code getStructureWithPieceAt} (breathable air, spawn overrides). Natural generation runs on a
     * region, not on the server level: only the command path gets the start recorded here.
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
        return ModStructures.CIVILIZATION.get();
    }
}
