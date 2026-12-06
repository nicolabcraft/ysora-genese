package fr.galacticscience.gscore.civilization;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModStructures;
import fr.galacticscience.gscore.worldgen.StructureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * The entrance of a civilization on the surface: a template (a bunker with a ramp, a glass kiosk, a mine mouth, a ruined stair, a
 * black gate) whose ground level is the layer {@link #GROUND_LAYER} of the template, and whose marker {@code shaft} stands where
 * the spiral well starts (see {@link ShaftPiece}). The DATA markers of the template:
 * <ul>
 * <li>{@code shaft}: the top of the well (the cell of the pillar, at the layer of the first step);</li>
 * <li>{@code door:<direction>}: the controller of an Ad Astra sliding door (bottom middle of its 3 x 3), the direction it looks
 * to, seen from the template (turned with it);</li>
 * <li>{@code air}: two of them, opposite corners of the air of the entrance (breathable in a safe civilization).</li>
 * </ul>
 * Vanilla glass in the template is swapped for the clear glass of Connected Glass when it is placed, and the columns that would
 * hang above lower ground get a foundation.
 */
public class EntrancePiece extends CivilizationPiece {
    /** The layer of the template that lies level with the surface (the first layer of the template above the ground). */
    public static final int GROUND_LAYER = 8;
    private static final int FOUNDATION_DEPTH = 16;

    @Nullable
    private BoundingBox airBox;
    private boolean airBoxDone;

    public EntrancePiece(StructureTemplateManager manager, ResourceLocation template, BlockPos pos, Rotation rotation) {
        super(ModStructures.ENTRANCE_PIECE.get(), manager, template, pos, rotation);
    }

    public EntrancePiece(StructureTemplateManager manager, CompoundTag tag) {
        super(ModStructures.ENTRANCE_PIECE.get(), manager, tag);
    }

    /** True inside the air of the entrance (between the two {@code air} markers), when the civilization is a safe one. */
    public boolean hasAir(BlockPos pos) {
        if (!airBoxDone) {
            List<Marker> found = markers("air");
            if (found.size() >= 2) {
                airBox = BoundingBox.fromCorners(found.get(0).pos(), found.get(1).pos());
            }
            airBoxDone = true;
        }
        return airBox != null && airBox.isInside(pos);
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
        // the markers are not placed (BlockIgnoreProcessor): the cell still holds the terrain; the doors are drawn by postProcess
        if (box.isInside(pos)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox clip, ChunkPos chunkPos, BlockPos pivot) {
        super.postProcess(level, structures, generator, random, clip, chunkPos, pivot);
        for (Marker door : markers("door")) {
            String[] parts = door.text().split(":");
            Direction facing = rotation.rotate(Direction.byName(parts.length > 1 ? parts[1] : "south"));
            StructureBlocks.slidingDoor(level, parts.length > 2 ? parts[2] : "iron_sliding_door", door.pos(), facing, clip);
        }
        BoundingBox area = new BoundingBox(Math.max(clip.minX(), boundingBox.minX()), boundingBox.minY(), Math.max(clip.minZ(), boundingBox.minZ()),
                Math.min(clip.maxX(), boundingBox.maxX()), boundingBox.maxY(), Math.min(clip.maxZ(), boundingBox.maxZ()));
        if (area.maxX() < area.minX() || area.maxZ() < area.minZ()) {
            return;
        }
        // The template has blocks from the layer of its marker "shaft" up (the layers under it are empty, only the box reaches down there).
        // The box can reach into the room far below (a short stair): the layers under the marker belong to the ground, never to the
        // foundation, or the cells of the room would be filled with stone from its ceiling down.
        BlockPos shaft = findMarker("shaft");
        int bottom = shaft == null ? area.minY() : Math.max(area.minY(), shaft.getY());
        BlockState foundation = ModBlocks.COBBLED_REGOLITH_STONE.get().defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = area.minX(); x <= area.maxX(); x++) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                for (int y = bottom; y <= area.maxY(); y++) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    BlockState swapped = StructureBlocks.swapGlass(state);
                    if (swapped != state) {
                        level.setBlock(cursor, swapped, 2);
                    }
                }
                // a column whose lowest block of the template stands over a hollow (the template over a lower slope): the foundation goes down to the ground
                cursor.set(x, bottom, z);
                BlockState lowest = level.getBlockState(cursor);
                if (!lowest.isAir() && lowest.getFluidState().isEmpty()) {
                    fill(level, cursor, x, z, bottom, foundation);
                }
            }
        }
    }

    private void fill(WorldGenLevel level, BlockPos.MutableBlockPos cursor, int x, int z, int lowest, BlockState foundation) {
        int floor = level.getMinBuildHeight() + 1;
        for (int y = lowest - 1; y >= Math.max(floor, lowest - FOUNDATION_DEPTH); y--) {
            cursor.set(x, y, z);
            BlockState state = level.getBlockState(cursor);
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                return;
            }
            level.setBlock(cursor, foundation, 2);
        }
    }
}
