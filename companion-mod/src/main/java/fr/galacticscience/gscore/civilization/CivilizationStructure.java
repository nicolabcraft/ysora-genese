package fr.galacticscience.gscore.civilization;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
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
import net.minecraft.world.level.Level;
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
 * An underground civilization of Ysora: one NBT template buried so that the stair of its well has between {@code steps_min} and
 * {@code steps_max} steps (the room lies that many blocks under the entrance, whatever the height of the ground: the surface of
 * Ysora is anywhere from 40 to 110). Without {@code steps_max} the old fixed window applies: the floor of the template at a height
 * between {@code min_y} and {@code max_y}. When {@code entrance} is given the structure also has the way down from the surface: an entrance template on the ground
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
            Codec.INT.optionalFieldOf("min_y", 0).forGetter(s -> s.minY),
            Codec.INT.optionalFieldOf("max_y", 0).forGetter(s -> s.maxY),
            Codec.INT.optionalFieldOf("steps_min", 0).forGetter(s -> s.stepsMin),
            Codec.INT.optionalFieldOf("steps_max", 0).forGetter(s -> s.stepsMax),
            Codec.STRING.optionalFieldOf("shaft", "none").forGetter(s -> s.shaft),
            ResourceLocation.CODEC.optionalFieldOf("entrance").forGetter(s -> Optional.ofNullable(s.entrance)))
            .apply(instance, (settings, template, minY, maxY, stepsMin, stepsMax, shaft, entrance) ->
                    new CivilizationStructure(settings, template, minY, maxY, stepsMin, stepsMax, shaft, entrance.orElse(null))));

    /** Rock that must remain between the roof of the template and the surface. */
    private static final int MIN_COVER = 5;
    private static final Logger LOGGER = LogUtils.getLogger();

    private final ResourceLocation template;
    private final int minY;
    private final int maxY;
    private final int stepsMin;
    private final int stepsMax;
    private final String shaft;
    @Nullable
    private final ResourceLocation entrance;

    protected CivilizationStructure(StructureSettings settings, ResourceLocation template, int minY, int maxY, int stepsMin, int stepsMax,
            String shaft, @Nullable ResourceLocation entrance) {
        super(settings);
        this.template = template;
        this.minY = minY;
        this.maxY = maxY;
        this.stepsMin = stepsMin;
        this.stepsMax = stepsMax;
        this.shaft = shaft;
        this.entrance = entrance;
    }

    /** Most steps over {@code steps_max} that a slope may add (the room keeps its roof under the ground) before the structure gives up. */
    private static final int STEPS_SLACK = 8;
    /** Fewest steps a well may have. */
    private static final int STEPS_FLOOR = 6;

    /** What the generation point settled on: where the room goes, how the entrance is turned and the layers the stair spans. */
    private record Layout(int floor, Rotation facing, int baseY, int topY, int steps) {
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        StructureTemplate tpl = context.structureTemplateManager().getOrCreate(template);
        Vec3i size = tpl.getSize();
        Rotation rotation = Rotation.getRandom(context.random());
        ChunkPos chunk = context.chunkPos();

        // the rotated footprint, centred on the middle of the chunk
        BlockPos probe = new BlockPos(0, 0, 0);
        BoundingBox box = tpl.getBoundingBox(CivilizationPiece.settings(tpl, rotation), probe);
        BlockPos centred = probe.offset(chunk.getMiddleBlockX() - box.getCenter().getX(), 0,
                chunk.getMiddleBlockZ() - box.getCenter().getZ());
        int lowest = context.heightAccessor().getMinBuildHeight() + 6;
        // {@code /place structure} cannot try another chunk: by hand, the best site is taken whatever the length of the stair
        boolean byHand = context.heightAccessor() instanceof Level;

        Layout layout = null;
        BlockPos origin = centred;
        int floor;
        if (stepsMax > 0 && entrance != null && !"none".equals(shaft)) {
            // the ground of Ysora is rough: nine sites around the middle of the chunk, the one with the shortest stair wins
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos site = centred.offset(dx * SHIFT, 0, dz * SHIFT);
                    Layout candidate = plan(context, tpl, rotation, box, site, lowest);
                    if (candidate != null && (layout == null || candidate.steps < layout.steps)) {
                        layout = candidate;
                        origin = site;
                    }
                }
            }
            if (layout == null || layout.steps > stepsMax + STEPS_SLACK && !byHand) {
                LOGGER.debug("[GS-CIV] {} given up in chunk {}: best stair {} steps (limit {})", template, chunk,
                        layout == null ? -1 : layout.steps, stepsMax + STEPS_SLACK);
                return Optional.empty();
            }
            floor = layout.floor;
            LOGGER.debug("[GS-CIV] {} in chunk {}: {} steps, floor {}, entrance chamber {}", template, chunk, layout.steps, floor, layout.topY);
        } else {
            int surface = lowestGround(context, box, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ());
            floor = Math.max(minY + context.random().nextInt(Math.max(1, maxY - minY + 1)), lowest);
            if (floor + size.getY() + MIN_COVER > surface) {
                return Optional.empty();
            }
        }
        BlockPos pos = new BlockPos(origin.getX(), floor, origin.getZ());
        Layout fixed = layout;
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
            Rotation facing = fixed != null ? fixed.facing : Rotation.getRandom(context.random());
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
            if (topMarker.getY() - baseY < STEPS_FLOOR) {
                return;
            }
            builder.addPiece(door);
            int plug = "gate".equals(shaft) ? well.getY() + 1 : -1;
            builder.addPiece(new ShaftPiece(well.getX(), well.getZ(), baseY, topMarker.getY(), well.getY(), wall.getOpposite(), shaft, plug));
        }));
    }

    /** How far the nine sites tried around the middle of the chunk are from one another. */
    private static final int SHIFT = 6;
    /** Rock over the roof of a room placed by its stair: the roof shell is buried, nothing more is asked (the ground is rough). */
    private static final int PLAN_COVER = 2;

    /** The lowest ground over the footprint of the template (nine points: corners, middles of the sides, centre). */
    private static int lowestGround(GenerationContext context, BoundingBox box, int middleX, int middleZ) {
        int halfX = (box.getXSpan() - 1) / 2;
        int halfZ = (box.getZSpan() - 1) / 2;
        int lowest = Integer.MAX_VALUE;
        for (int gx = -1; gx <= 1; gx++) {
            for (int gz = -1; gz <= 1; gz++) {
                lowest = Math.min(lowest, context.chunkGenerator().getFirstOccupiedHeight(middleX + gx * halfX, middleZ + gz * halfZ,
                        Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()));
            }
        }
        return lowest;
    }

    /**
     * Where the room goes on this site so that the stair has between {@code steps_min} and {@code steps_max} steps: the first layer of
     * air of the room lies that many blocks under the layer of the entrance chamber, which follows the ground at the well. The roof of
     * the room also stays {@link #PLAN_COVER} blocks under the lowest ground of its footprint: on a slope the stair gets longer.
     */
    @Nullable
    private Layout plan(GenerationContext context, StructureTemplate tpl, Rotation rotation, BoundingBox box, BlockPos origin, int lowest) {
        CivilizationPiece flat = new CivilizationPiece(context.structureTemplateManager(), template, origin, rotation);
        List<CivilizationPiece.Marker> wells = flat.markers("shaft");
        if (wells.isEmpty()) {
            return null;
        }
        String[] parts = wells.get(0).text().split(":");
        int dy = parts.length > 1 ? Integer.parseInt(parts[1]) : 5;
        BlockPos well = wells.get(0).pos();
        Rotation facing = Rotation.getRandom(context.random());
        int ground = context.chunkGenerator().getFirstOccupiedHeight(well.getX(), well.getZ(), Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
        EntrancePiece trial = new EntrancePiece(context.structureTemplateManager(), entrance,
                new BlockPos(0, ground - 1 - EntrancePiece.GROUND_LAYER, 0), facing);
        BlockPos top = trial.findMarker("shaft");
        if (top == null) {
            return null;
        }
        int surface = lowestGround(context, box, origin.getX() + box.getCenter().getX(), origin.getZ() + box.getCenter().getZ());
        int steps = stepsMin + context.random().nextInt(Math.max(1, stepsMax - stepsMin + 1));
        // the template placed at height 0 has its first layer of air at (marker height - dy)
        int baseOffset = well.getY() - dy;
        int floor = top.getY() - steps - baseOffset;
        floor = Math.max(Math.min(floor, surface - tpl.getSize().getY() - PLAN_COVER), lowest);
        int baseY = floor + baseOffset;
        int real = top.getY() - baseY;
        if (real < STEPS_FLOOR) {
            return null;
        }
        return new Layout(floor, facing, baseY, top.getY(), real);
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
