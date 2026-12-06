package fr.galacticscience.gscore.village;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import fr.galacticscience.gscore.worldgen.StructureBlocks;

/**
 * The drawing of a village, as a pure function of its seed: a map of blocks (world heights, positions relative to the origin of
 * the structure), the places where villagers appear, and the volumes of breathable air. {@code hard} cells are always written,
 * {@code soft} cells only where the ground is air, a plant or a fluid (foundations, the lining of a cavern roof).
 */
public final class VillagePlan {
    /** A volume of air, in positions relative to the origin of the structure. */
    public interface Air {
        boolean contains(int x, int y, int z);
    }

    /** Where a villager appears: marker {@code villager:survivor} or {@code villager:vanilla} (takes the job of a work station). */
    public record Spot(int x, int y, int z, String marker) {
    }

    public static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final Map<Long, BlockState> hard = new HashMap<>();
    private final Map<Long, BlockState> soft = new HashMap<>();
    public final List<Spot> spots = new ArrayList<>();
    public final List<Air> air = new ArrayList<>();
    /** Columns {x, z, topY} filled downwards with stone while the ground is air, a plant or a fluid (floors that must not hang). */
    public final List<int[]> columns = new ArrayList<>();
    /** Counts for the test command: houses and work stations. */
    public int houses;
    /** Floor block of the level where people live (the test view is drawn from there). */
    public int floorRef;
    public int fields;
    /** The one chest of rations (x, y, z relative to the origin), set by {@link VillageParts#stash}; null when no house had room. */
    @Nullable
    public int[] stash;
    /** Every house furnished, in order: the chest goes in the largest. */
    public final List<VillageParts.House> homes = new ArrayList<>();
    /** Test aid: the zone map of the main layout, see {@code Layout#zoneMap}. */
    public String zones = "";
    public String kind = "";
    public final List<String> notes = new ArrayList<>();
    private int minX = Integer.MAX_VALUE;
    private int minY = Integer.MAX_VALUE;
    private int minZ = Integer.MAX_VALUE;
    private int maxX = Integer.MIN_VALUE;
    private int maxY = Integer.MIN_VALUE;
    private int maxZ = Integer.MIN_VALUE;

    public static long key(int x, int y, int z) {
        return ((long) (x + 512) << 19) | ((long) (z + 512) << 9) | (y + 64);
    }

    public static int keyX(long k) {
        return (int) (k >> 19) - 512;
    }

    public static int keyZ(long k) {
        return (int) ((k >> 9) & 1023) - 512;
    }

    public static int keyY(long k) {
        return (int) (k & 511) - 64;
    }

    private void grow(int x, int y, int z) {
        minX = Math.min(minX, x);
        minY = Math.min(minY, y);
        minZ = Math.min(minZ, z);
        maxX = Math.max(maxX, x);
        maxY = Math.max(maxY, y);
        maxZ = Math.max(maxZ, z);
    }

    public void set(int x, int y, int z, BlockState state) {
        if (Math.abs(x) > 500 || Math.abs(z) > 500 || y < -60 || y > 440) {
            return;
        }
        hard.put(key(x, y, z), state);
        grow(x, y, z);
    }

    public void soft(int x, int y, int z, BlockState state) {
        if (Math.abs(x) > 500 || Math.abs(z) > 500 || y < -60 || y > 440) {
            return;
        }
        if (!hard.containsKey(key(x, y, z))) {
            soft.put(key(x, y, z), state);
            grow(x, y, z);
        }
    }

    public void column(int x, int z, int topY) {
        columns.add(new int[] {x, z, topY});
        grow(x, topY, z);
    }

    public void clear(int x, int y, int z) {
        set(x, y, z, AIR);
    }

    @Nullable
    public BlockState get(int x, int y, int z) {
        return hard.get(key(x, y, z));
    }

    public boolean isSolid(int x, int y, int z) {
        BlockState state = hard.get(key(x, y, z));
        return state != null && !state.isAir();
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    set(x, y, z, state);
                }
            }
        }
    }

    public void carve(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, AIR);
    }

    public void spot(int x, int y, int z, String marker) {
        spots.add(new Spot(x, y, z, marker));
    }

    public Map<Long, BlockState> hardCells() {
        return hard;
    }

    public Map<Long, BlockState> softCells() {
        return soft;
    }

    /** True where the village holds breathable air: a volume of {@link #air}, or any cell the plan clears itself (rooms, tunnels, light wells). */
    public boolean hasAir(int x, int y, int z) {
        BlockState state = hard.get(key(x, y, z));
        if (state != null && state.isAir()) {
            return true;
        }
        return inVolume(x, y, z);
    }

    private boolean inVolume(int x, int y, int z) {
        for (Air shape : air) {
            if (shape.contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    /**
     * True when a creature of the village can be in this cell: a cell the plan clears, or a cell of an air volume that the plan fills with
     * nothing. A cell the plan fills with a block (wall, furniture, glass) is not open. See {@code VillagePiece#seal}.
     */
    public boolean isOpen(int x, int y, int z) {
        BlockState state = hard.get(key(x, y, z));
        return state != null ? state.isAir() : inVolume(x, y, z);
    }

    /** True when the plan decides this cell itself (a block or an explicit clear): the lining never touches it. */
    public boolean isHard(int x, int y, int z) {
        return hard.containsKey(key(x, y, z));
    }

    /** Box of every cell the plan holds, relative to the origin (min x, y, z, max x, y, z). */
    public int[] extent() {
        return new int[] {minX, minY, minZ, maxX, maxY, maxZ};
    }

    /** Box of everything drawn, relative to the origin; absolute with {@code ox, oz}. */
    public BoundingBox box(int ox, int oz) {
        return new BoundingBox(ox + minX, minY, oz + minZ, ox + maxX, maxY, oz + maxZ);
    }

    // ------------------------------------------------------------------ blocks by name (the pack may lack a mod: fall back)

    public static BlockState block(String id, Block fallback) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElse(fallback).defaultBlockState();
    }

    public static BlockState with(BlockState state, String property, String value) {
        return StructureBlocks.with(state, property, value);
    }

    public static BlockState facing(BlockState state, Direction direction) {
        return with(state, "facing", direction.getName());
    }

    public static Direction left(Direction d) {
        return d.getCounterClockWise();
    }

    public static Direction right(Direction d) {
        return d.getClockWise();
    }

    public static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    /** Index of a horizontal direction in {@link #HORIZONTAL} ({@code get2DDataValue} orders them south, west, north, east: not the same). */
    public static int horizontalIndex(Direction d) {
        for (int i = 0; i < HORIZONTAL.length; i++) {
            if (HORIZONTAL[i] == d) {
                return i;
            }
        }
        return 0;
    }

    public static <T> T pick(Random random, List<T> list) {
        return list.get(random.nextInt(list.size()));
    }

    public static int between(Random random, int lo, int hi) {
        return lo + random.nextInt(hi - lo + 1);
    }

    public static double hash(int x, int y, int z, int salt) {
        long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L ^ salt * 2654435761L;
        h ^= h >>> 15;
        h *= 0x2c1b3c6dL;
        h ^= h >>> 12;
        return (h & 0xFFFFF) / (double) 0x100000;
    }
}
