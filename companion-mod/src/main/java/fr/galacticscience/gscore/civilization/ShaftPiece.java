package fr.galacticscience.gscore.civilization;

import fr.galacticscience.gscore.registry.ModStructures;
import fr.galacticscience.gscore.worldgen.StructureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The way down of a civilization: a spiral staircase in a well of 3 x 3 around a central pillar, from the room of the
 * civilization (where the last step stands on its floor) up to the entrance chamber on the surface (see {@link EntrancePiece}).
 *
 * <p>One step per block of height, one step per cell of the ring around the pillar, turning clockwise on the way down: a step is
 * a stair whose back (its tall half) lies on the side the climber walks to when he enters it, so the way up is a flight of half
 * blocks (no jump, corners included), and the way down a flight you simply walk. Inside the room the well has no walls (the steps wind around the pillar in the open); above the
 * ceiling it is lined with a wall of 5 x 5. The last steps at the top leave an opening in the floor of the chamber; the rest of
 * the ring is capped with floor, so nobody falls down the well by walking around it.
 *
 * <p>The vault is the one well with a plug of obsidian across it, three blocks thick, just above the room: the way in has to be
 * mined.
 */
public class ShaftPiece extends StructurePiece {
    /** The ring around the pillar, clockwise seen from above (x east, z south): the corners and the middle of each side. */
    private static final int[][] RING = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};
    /** Steps that stay open in the floor of the chamber, after the first one (the headroom of the first flight). */
    private static final int OPEN_STEPS = 3;
    private static final int PLUG_THICKNESS = 3;

    /** The blocks of a well, by name: they are looked up when the piece is placed, so a missing mod falls back on stone brick. */
    private record Style(String stairs, String lining, String liningAlt, String pillar, String light, int lightEvery, String cap) {
    }

    private static Style style(String kind) {
        return switch (kind) {
            case "bunker" -> new Style("ad_astra:iron_plating_stairs", "ad_astra:iron_plating", "ad_astra:iron_plating",
                    "ad_astra:iron_pillar", "minecraft:sea_lantern", 4, "ad_astra:iron_plating");
            case "kiosk" -> new Style("minecraft:stone_brick_stairs", "minecraft:stone_bricks", "minecraft:mossy_stone_bricks",
                    "minecraft:chiseled_stone_bricks", "minecraft:sea_lantern", 4, "minecraft:polished_andesite");
            case "mine" -> new Style("minecraft:cobbled_deepslate_stairs", "minecraft:cobbled_deepslate", "minecraft:tuff",
                    "minecraft:dark_oak_log", "minecraft:soul_lantern", 6, "minecraft:cobbled_deepslate");
            case "gate" -> new Style("minecraft:polished_blackstone_brick_stairs", "minecraft:polished_blackstone_bricks",
                    "minecraft:cracked_polished_blackstone_bricks", "minecraft:chiseled_polished_blackstone",
                    "minecraft:soul_lantern", 6, "minecraft:polished_blackstone");
            default -> new Style("minecraft:polished_blackstone_brick_stairs", "minecraft:polished_blackstone_bricks",
                    "minecraft:cracked_polished_blackstone_bricks", "minecraft:chiseled_polished_blackstone",
                    "minecraft:soul_lantern", 6, "minecraft:polished_blackstone_bricks");
        };
    }

    private final int centerX;
    private final int centerZ;
    private final int baseY;
    private final int topY;
    private final int liningFrom;
    private final Direction exit;
    private final String kind;
    private final int plugFrom;

    /**
     * @param baseY      the first layer of air of the room (where the last step stands)
     * @param topY       the layer of the first step at the top (level with the floor of the chamber)
     * @param liningFrom first layer of the wall of the well (the layer above the ceiling of the room)
     * @param exit       the side of the well the way leads out to at the bottom (away from the wall of the room)
     * @param plugFrom   first layer of the plug of obsidian, or -1 for none
     */
    public ShaftPiece(int centerX, int centerZ, int baseY, int topY, int liningFrom, Direction exit, String kind, int plugFrom) {
        super(ModStructures.SHAFT_PIECE.get(), 0, new BoundingBox(centerX - 2, baseY, centerZ - 2, centerX + 2, topY, centerZ + 2));
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.baseY = baseY;
        this.topY = topY;
        this.liningFrom = liningFrom;
        this.exit = exit;
        this.kind = kind;
        this.plugFrom = plugFrom;
    }

    public ShaftPiece(CompoundTag tag) {
        super(ModStructures.SHAFT_PIECE.get(), tag);
        this.centerX = tag.getInt("CX");
        this.centerZ = tag.getInt("CZ");
        this.baseY = tag.getInt("BY");
        this.topY = tag.getInt("TY");
        this.liningFrom = tag.getInt("LY");
        this.exit = Direction.byName(tag.getString("Exit"));
        this.kind = tag.getString("Kind");
        this.plugFrom = tag.getInt("Plug");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("CX", centerX);
        tag.putInt("CZ", centerZ);
        tag.putInt("BY", baseY);
        tag.putInt("TY", topY);
        tag.putInt("LY", liningFrom);
        tag.putString("Exit", exit == null ? "north" : exit.getName());
        tag.putString("Kind", kind);
        tag.putInt("Plug", plugFrom);
    }

    /** True for the cells of the well itself (3 x 3, from the floor of the room to the floor of the chamber): the air of a safe civilization. */
    public boolean hasAir(BlockPos pos) {
        return Math.abs(pos.getX() - centerX) <= 1 && Math.abs(pos.getZ() - centerZ) <= 1 && pos.getY() >= baseY && pos.getY() <= topY;
    }

    private static int edge(Direction direction) {
        return switch (direction) {
            case NORTH -> 1;
            case EAST -> 3;
            case SOUTH -> 5;
            default -> 7;
        };
    }

    private static Direction between(int[] from, int[] to) {
        int dx = to[0] - from[0];
        int dz = to[1] - from[1];
        if (dx != 0) {
            return dx > 0 ? Direction.EAST : Direction.WEST;
        }
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static Block block(String id, Block fallback) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElse(fallback);
    }

    private static void put(WorldGenLevel level, BoundingBox clip, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (clip.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox clip, ChunkPos chunkPos, BlockPos pivot) {
        Style style = style(kind);
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState lining = block(style.lining, Blocks.STONE_BRICKS).defaultBlockState();
        BlockState liningAlt = block(style.liningAlt, Blocks.STONE_BRICKS).defaultBlockState();
        BlockState pillar = block(style.pillar, Blocks.STONE_BRICKS).defaultBlockState();
        BlockState light = block(style.light, Blocks.SEA_LANTERN).defaultBlockState();
        BlockState cap = block(style.cap, Blocks.STONE_BRICKS).defaultBlockState();
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        Block stairs = block(style.stairs, Blocks.STONE_BRICK_STAIRS);

        int top = topY - baseY;
        int b = edge(exit);
        // the cells of the steps by height: p(i) = RING[(b - 1 - i) mod 8], the cell below the first step (i = -1) is the way out
        int[][] stepCell = new int[top + 1][];
        for (int i = 0; i <= top; i++) {
            stepCell[i] = RING[Math.floorMod(b - 1 - i, 8)];
        }
        int plugTo = plugFrom < 0 ? Integer.MIN_VALUE : plugFrom + PLUG_THICKNESS - 1;
        for (int y = baseY; y <= topY; y++) {
            boolean plug = plugFrom >= 0 && y >= plugFrom && y <= plugTo;
            int i = y - baseY;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int x = centerX + dx;
                    int z = centerZ + dz;
                    if (!clip.isInside(new BlockPos(x, y, z))) {
                        continue;
                    }
                    boolean outer = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (outer) {
                        if (y >= liningFrom && y < topY) {
                            put(level, clip, x, y, z, (x * 7 + y * 13 + z * 31) % 5 == 0 ? liningAlt : lining);
                        }
                        continue;
                    }
                    if (plug) {
                        put(level, clip, x, y, z, obsidian);
                        continue;
                    }
                    if (dx == 0 && dz == 0) {
                        boolean lit = y == topY || i % style.lightEvery == style.lightEvery - 1;
                        put(level, clip, x, y, z, lit ? light : pillar);
                        continue;
                    }
                    int[] here = {dx, dz};
                    BlockState state = air;
                    int stepIndex = indexOf(stepCell, i, here);
                    if (stepIndex == i) {
                        // the back of the step (its tall half) is on the side the climber walks towards ON ENTERING it: from the cell
                        // below on the ring (the way out for the first step). Facing the next step instead would make every
                        // corner a wall of one block high to a climber coming in sideways.
                        int[] previous = i > 0 ? stepCell[i - 1] : RING[b];
                        Direction facing = between(previous, here);
                        state = StructureBlocks.with(StructureBlocks.with(StructureBlocks.with(stairs.defaultBlockState(),
                                "facing", facing.getName()), "half", "bottom"), "shape", "straight");
                    } else if (y == topY && !isOpen(stepCell, top, here)) {
                        state = cap;
                    }
                    put(level, clip, x, y, z, state);
                }
            }
        }
        if (kept(kind)) {
            keepInhabitants(level, clip, stepCell, b);
        }
    }

    /** The wells of the inhabited civilizations are guarded: the villagers of the room do not climb the stair out of it. */
    private static boolean kept(String kind) {
        return "bunker".equals(kind) || "kiosk".equals(kind);
    }

    /**
     * Villagers walk up stairs: left alone, the inhabitants of a room wander up the well to the surface. At the foot of the well the
     * first step has three floor cells around it besides the second step: the one on the ring is closed by a fence gate (a
     * villager does not open one, a player does), the two outside the ring by bars or a low wall, two blocks high.
     */
    private void keepInhabitants(WorldGenLevel level, BoundingBox clip, int[][] stepCell, int exitEdge) {
        int[] first = stepCell[0];
        int[] second = stepCell.length > 1 ? stepCell[1] : null;
        int[] way = RING[exitEdge];
        BlockState post = block("bunker".equals(kind) ? "minecraft:iron_bars" : "minecraft:stone_brick_wall", Blocks.COBBLESTONE_WALL).defaultBlockState();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int dx = first[0] + side.getStepX();
            int dz = first[1] + side.getStepZ();
            if (second != null && second[0] == dx && second[1] == dz) {
                continue;
            }
            if (dx == way[0] && dz == way[1]) {
                Direction through = between(way, first);
                put(level, clip, centerX + dx, baseY, centerZ + dz,
                        Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, through));
            } else {
                put(level, clip, centerX + dx, baseY, centerZ + dz, post);
                put(level, clip, centerX + dx, baseY + 1, centerZ + dz, post);
            }
        }
    }

    /** {@code i} when the cell of the step of this height is {@code here}, else -1. */
    private static int indexOf(int[][] stepCell, int i, int[] here) {
        return stepCell[i][0] == here[0] && stepCell[i][1] == here[1] ? i : -1;
    }

    /** The cells left open in the floor at the top: the few steps right after the first one, going down. */
    private static boolean isOpen(int[][] stepCell, int top, int[] here) {
        for (int k = 1; k <= OPEN_STEPS; k++) {
            int[] cell = stepCell[Math.max(0, top - k)];
            if (cell[0] == here[0] && cell[1] == here[1]) {
                return true;
            }
        }
        return false;
    }
}
