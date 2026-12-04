package fr.galacticscience.gscore.civilization;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * of the template), plus, when {@code entrance} is given, the way down from the surface: an entrance template on the ground
 * ({@link EntrancePiece}: bunker, kiosk, mine mouth...) and a spiral stair in a well ({@link ShaftPiece}) from the marker
 * {@code shaft:<height above the floor>:<side of the wall>} of the room to the marker {@code shaft} of the entrance. {@code shaft}
 * names the style of the well. Biomes, spacing and spawn overrides are datapack, like for any structure.
 *
 * <p>Whether the air inside is breathable does not depend on this class: it depends on the structure being in the tag
 * {@code ysora:breathable} (see {@code OxygenRules}).
 */
public class CivilizationStructure extends Structure {
    public static final MapCodec<CivilizationStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template),
            Codec.INT.fieldOf("min_y").forGetter(s -> s.minY),
            Codec.INT.fieldOf("max_y").forGetter(s -> s.maxY),
            Codec.STRING.optionalFieldOf("shaft", "none").forGetter(s -> s.shaft),
            ResourceLocation.CODEC.optionalFieldOf("entrance").forGetter(s -> Optional.ofNullable(s.entrance)))
            .apply(instance, (settings, template, minY, maxY, shaft, entrance) ->
                    new CivilizationStructure(settings, template, minY, maxY, shaft, entrance.orElse(null))));

    /** Rock that must remain between the roof of the template and the surface. */
    private static final int MIN_COVER = 5;
    private static final int[][] SAMPLES = {{0, 0}, {-12, -12}, {12, -12}, {-12, 12}, {12, 12}};

    private final ResourceLocation template;
    private final int minY;
    private final int maxY;
    private final String shaft;
    @Nullable
    private final ResourceLocation entrance;

    protected CivilizationStructure(StructureSettings settings, ResourceLocation template, int minY, int maxY, String shaft,
            @Nullable ResourceLocation entrance) {
        super(settings);
        this.template = template;
        this.minY = minY;
        this.maxY = maxY;
        this.shaft = shaft;
        this.entrance = entrance;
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
        return Optional.of(new GenerationStub(pos, builder -> {
            CivilizationPiece piece = new CivilizationPiece(context.structureTemplateManager(), template, pos, rotation);
            builder.addPiece(piece);
            if ("none".equals(shaft) || entrance == null) {
                return;
            }
            // the well starts at the marker "shaft:<dy>:<wall>" of the room: dy blocks above the first layer of air, against the wall
            CivilizationPiece.Marker marker = piece.markers("shaft").isEmpty() ? null : piece.markers("shaft").get(0);
            if (marker == null) {
                return;
            }
            String[] parts = marker.text().split(":");
            int dy = parts.length > 1 ? Integer.parseInt(parts[1]) : 5;
            Direction wall = rotation.rotate(Direction.byName(parts.length > 2 ? parts[2] : "south"));
            BlockPos well = marker.pos();
            int ground = context.chunkGenerator().getFirstOccupiedHeight(well.getX(), well.getZ(), Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(), context.randomState());
            // the entrance, turned any way, with its marker "shaft" over the well and its ground level on the surface
            Rotation facing = Rotation.getRandom(context.random());
            BlockPos at = new BlockPos(0, ground - 1 - EntrancePiece.GROUND_LAYER, 0);
            EntrancePiece trial = new EntrancePiece(context.structureTemplateManager(), entrance, at, facing);
            BlockPos top = trial.findMarker("shaft");
            if (top == null) {
                return;
            }
            EntrancePiece door = new EntrancePiece(context.structureTemplateManager(), entrance,
                    at.offset(well.getX() - top.getX(), 0, well.getZ() - top.getZ()), facing);
            BlockPos topMarker = door.findMarker("shaft");
            int baseY = well.getY() - dy;
            if (topMarker.getY() - baseY < 6) {
                return;
            }
            builder.addPiece(door);
            int plug = "gate".equals(shaft) ? well.getY() + 1 : -1;
            builder.addPiece(new ShaftPiece(well.getX(), well.getZ(), baseY, topMarker.getY(), well.getY(), wall.getOpposite(), shaft, plug));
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
