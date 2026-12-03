package fr.galacticscience.gscore.civilization;

import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The way in of a civilization: a vertical shaft with a ladder from the marker of the template up to the open air, lined with
 * stone, with a small mark on the surface so that a patient player can find it. Kinds:
 * <ul>
 * <li>{@code good}: a wooden hatch and two beacons of sea lantern (a safe place);</li>
 * <li>{@code bad}: a bare hole between heaps of rubble and a skull on a post (a camp of raiders);</li>
 * <li>{@code vault}: a hole between two black pillars with a soul lantern, down to a plug of obsidian.</li>
 * </ul>
 * Every cell is clipped to the chunk being generated: the piece spans several chunks.
 */
public class ShaftPiece extends StructurePiece {
    private final BlockPos base;
    private final int top;
    private final String kind;

    public ShaftPiece(BlockPos base, int top, String kind) {
        super(ModStructures.SHAFT_PIECE.get(), 0, new BoundingBox(base.getX() - 1, base.getY(), base.getZ() - 1,
                base.getX() + 1, Math.max(top, base.getY()) + 4, base.getZ() + 1));
        this.base = base;
        this.top = Math.max(top, base.getY());
        this.kind = kind;
    }

    public ShaftPiece(CompoundTag tag) {
        super(ModStructures.SHAFT_PIECE.get(), tag);
        this.base = new BlockPos(tag.getInt("BX"), tag.getInt("BY"), tag.getInt("BZ"));
        this.top = tag.getInt("Top");
        this.kind = tag.getString("Kind");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("BX", base.getX());
        tag.putInt("BY", base.getY());
        tag.putInt("BZ", base.getZ());
        tag.putInt("Top", top);
        tag.putString("Kind", kind);
    }

    private static void put(WorldGenLevel level, BoundingBox clip, BlockPos pos, BlockState state) {
        if (clip.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox clip, ChunkPos chunkPos, BlockPos pivot) {
        BlockState lining = ModBlocks.COBBLED_REGOLITH_STONE.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        // the ladder leans on the south wall: it faces north
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        int x = base.getX();
        int z = base.getZ();
        // the surface block is at top - 1: the lining stops two blocks under it so the opening is a plain hole
        for (int y = base.getY(); y <= top + 3; y++) {
            boolean belowSurface = y <= top - 2;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos pos = new BlockPos(x + dx, y, z + dz);
                    if (dx == 0 && dz == 0) {
                        if (y == top - 1 && "good".equals(kind)) {
                            put(level, clip, pos, Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
                                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                                    .setValue(BlockStateProperties.HALF, Half.TOP));
                        } else if (y <= top - 2) {
                            put(level, clip, pos, ladder);
                        } else {
                            put(level, clip, pos, air);
                        }
                    } else if (belowSurface) {
                        put(level, clip, pos, lining);
                    }
                }
            }
        }
        surfaceMark(level, clip, x, z);
    }

    private void surfaceMark(WorldGenLevel level, BoundingBox clip, int x, int z) {
        BlockState wall = Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState();
        switch (kind) {
            case "good" -> {
                for (int dx = -1; dx <= 1; dx += 2) {
                    for (int dz = -1; dz <= 1; dz += 2) {
                        put(level, clip, new BlockPos(x + dx, top - 1, z + dz), ModBlocks.COBBLED_REGOLITH_STONE.get().defaultBlockState());
                        put(level, clip, new BlockPos(x + dx, top, z + dz), wall);
                        put(level, clip, new BlockPos(x + dx, top + 1, z + dz), wall);
                        put(level, clip, new BlockPos(x + dx, top + 2, z + dz), Blocks.SEA_LANTERN.defaultBlockState());
                    }
                }
            }
            case "bad" -> {
                BlockState rubble = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                put(level, clip, new BlockPos(x - 1, top, z), rubble);
                put(level, clip, new BlockPos(x + 1, top, z + 1), rubble);
                put(level, clip, new BlockPos(x + 1, top + 1, z + 1), rubble);
                put(level, clip, new BlockPos(x, top, z - 1), rubble);
                put(level, clip, new BlockPos(x - 1, top, z + 1), wall);
                put(level, clip, new BlockPos(x - 1, top + 1, z + 1), wall);
                put(level, clip, new BlockPos(x - 1, top + 2, z + 1), Blocks.SKELETON_SKULL.defaultBlockState()
                        .setValue(BlockStateProperties.ROTATION_16, 4));
            }
            case "vault" -> {
                BlockState pillar = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
                for (int dx = -1; dx <= 1; dx += 2) {
                    for (int y = top - 1; y <= top + 2; y++) {
                        put(level, clip, new BlockPos(x + dx, y, z), pillar);
                    }
                    put(level, clip, new BlockPos(x + dx, top + 3, z), Blocks.SOUL_LANTERN.defaultBlockState());
                }
            }
            default -> {
            }
        }
    }
}
