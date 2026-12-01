package fr.galacticscience.gscore.engine;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shape of the Stellar Engine, relative to the engine core C (the master block).
 *
 * <pre>
 *   base      9 x 9 of stellar_casing one block under the core (the core stands on its middle)
 *   pillars   a column of 2 stellar_casing on each corner of the 7 x 7 outline, from the base up to ring 1
 *   ring n    the 7 x 7 outline (24 blocks) of stellar_ring at height 1 + n above the core, n from 1 to 5
 *   rift      the 3 blocks above the core, free for the portal of ring 5
 * </pre>
 *
 * The rings are floating hoops one on top of the other, so the core stays reachable from every side.
 */
public final class EngineStructure {
    public static final int RING_COUNT = 5;
    /** The base reaches this far from the core on each axis (9 x 9). */
    public static final int BASE_RADIUS = 4;
    /** The rings and the pillars stand this far from the core on each axis (7 x 7 outline). */
    public static final int RING_RADIUS = 3;
    /** Height of ring 1 above the core. */
    public static final int FIRST_RING_HEIGHT = 2;
    /** Height of the rift column above the core. */
    public static final int RIFT_HEIGHT = 3;
    /** Blocks above the core that {@link #build} clears. */
    public static final int CLEARANCE = FIRST_RING_HEIGHT + RING_COUNT;

    /** What is missing from a part of the structure: how many blocks, and the first one found. */
    public record Missing(int count, @Nullable BlockPos first) {
        public boolean isComplete() {
            return count == 0;
        }
    }

    /** The result of looking at the whole structure: the base and the number of rings built one after the other. */
    public record Scan(boolean casingComplete, int builtRings) {
    }

    public static List<BlockPos> casing(BlockPos core) {
        List<BlockPos> positions = new ArrayList<>();
        for (int dx = -BASE_RADIUS; dx <= BASE_RADIUS; dx++) {
            for (int dz = -BASE_RADIUS; dz <= BASE_RADIUS; dz++) {
                positions.add(core.offset(dx, -1, dz));
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int dy = 0; dy < FIRST_RING_HEIGHT; dy++) {
                    positions.add(core.offset(sx * RING_RADIUS, dy, sz * RING_RADIUS));
                }
            }
        }
        return positions;
    }

    /** Height above the core of ring {@code ring} (1 to 5). */
    public static int ringHeight(int ring) {
        return FIRST_RING_HEIGHT + ring - 1;
    }

    public static List<BlockPos> ring(BlockPos core, int ring) {
        List<BlockPos> positions = new ArrayList<>();
        int dy = ringHeight(ring);
        for (int dx = -RING_RADIUS; dx <= RING_RADIUS; dx++) {
            for (int dz = -RING_RADIUS; dz <= RING_RADIUS; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) == RING_RADIUS) {
                    positions.add(core.offset(dx, dy, dz));
                }
            }
        }
        return positions;
    }

    /** The column above the core where the Rift opens. */
    public static List<BlockPos> riftColumn(BlockPos core) {
        List<BlockPos> positions = new ArrayList<>();
        for (int dy = 1; dy <= RIFT_HEIGHT; dy++) {
            positions.add(core.above(dy));
        }
        return positions;
    }

    /** Where something arriving at the engine stands: two blocks beside the core, on the base. */
    public static BlockPos arrival(BlockPos core) {
        return core.east(2);
    }

    /** True if every chunk the structure touches is loaded. */
    public static boolean isLoaded(ServerLevel level, BlockPos core) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if (!level.isLoaded(core.offset(sx * BASE_RADIUS, 0, sz * BASE_RADIUS))) {
                    return false;
                }
            }
        }
        return true;
    }

    public static Missing missingCasing(ServerLevel level, BlockPos core) {
        return missing(level, casing(core), false);
    }

    public static Missing missingRing(ServerLevel level, BlockPos core, int ring) {
        return missing(level, ring(core, ring), true);
    }

    private static Missing missing(ServerLevel level, List<BlockPos> positions, boolean rings) {
        Block expected = rings ? ModBlocks.STELLAR_RING.get() : ModBlocks.STELLAR_CASING.get();
        int count = 0;
        BlockPos first = null;
        for (BlockPos pos : positions) {
            if (!level.getBlockState(pos).is(expected)) {
                count++;
                if (first == null) {
                    first = pos;
                }
            }
        }
        return new Missing(count, first);
    }

    /** Looks at the base and at the rings in order. Null if a chunk of the structure is not loaded. */
    @Nullable
    public static Scan scan(ServerLevel level, BlockPos core) {
        if (!isLoaded(level, core)) {
            return null;
        }
        if (!missingCasing(level, core).isComplete()) {
            return new Scan(false, 0);
        }
        int built = 0;
        while (built < RING_COUNT && missingRing(level, core, built + 1).isComplete()) {
            built++;
        }
        return new Scan(true, built);
    }

    /**
     * Builds the engine with {@code rings} rings around {@code core}, for the test command and for maps: clears the
     * volume, lays the base, the pillars and the rings (dark, the engine lights the active ones) and puts the core.
     */
    public static void build(ServerLevel level, BlockPos core, int rings) {
        for (int dx = -BASE_RADIUS; dx <= BASE_RADIUS; dx++) {
            for (int dz = -BASE_RADIUS; dz <= BASE_RADIUS; dz++) {
                for (int dy = 0; dy <= CLEARANCE; dy++) {
                    level.setBlock(core.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        BlockState casing = ModBlocks.STELLAR_CASING.get().defaultBlockState();
        for (BlockPos pos : casing(core)) {
            level.setBlock(pos, casing, Block.UPDATE_CLIENTS);
        }
        BlockState ring = ModBlocks.STELLAR_RING.get().defaultBlockState();
        for (int n = 1; n <= Math.min(rings, RING_COUNT); n++) {
            for (BlockPos pos : ring(core, n)) {
                level.setBlock(pos, ring, Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(core, ModBlocks.STELLAR_ENGINE_CORE.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    private EngineStructure() {
    }
}
