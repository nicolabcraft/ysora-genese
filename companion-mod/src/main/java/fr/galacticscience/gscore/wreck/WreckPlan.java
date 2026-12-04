package fr.galacticscience.gscore.wreck;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.LongPredicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Everything the wreck wants to change, kept in memory until {@link #apply()} writes it in one pass.
 * Terrain removals ({@link #cut}) are kept apart from placed blocks: a cut leaves a column free to be filled again.
 */
final class WreckPlan {
    private final ServerLevel level;
    private final Map<Long, BlockState> blocks = new HashMap<>();
    private final Set<Long> cuts = new HashSet<>();

    WreckPlan(ServerLevel level) {
        this.level = level;
    }

    void put(int x, int y, int z, BlockState state) {
        if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
            return;
        }
        blocks.put(BlockPos.asLong(x, y, z), state);
    }

    void cut(int x, int y, int z) {
        if (y >= level.getMinBuildHeight() && y < level.getMaxBuildHeight()) {
            cuts.add(BlockPos.asLong(x, y, z));
        }
    }

    boolean has(int x, int y, int z) {
        return blocks.containsKey(BlockPos.asLong(x, y, z));
    }

    /** The planned state, or the state of the world when nothing is planned there. */
    BlockState get(int x, int y, int z) {
        long key = BlockPos.asLong(x, y, z);
        BlockState planned = blocks.get(key);
        if (planned != null) {
            return planned;
        }
        if (cuts.contains(key)) {
            return Blocks.AIR.defaultBlockState();
        }
        return level.getBlockState(new BlockPos(x, y, z));
    }

    /** Writes the cuts, then the blocks. Returns the number of blocks that really changed. */
    int apply() {
        return apply(key -> true);
    }

    /** Writes only what lies outside the circle of the given radius around the column (cx, cz). */
    int applyOutside(int cx, int cz, int radius) {
        return apply(key -> !inCircle(key, cx, cz, radius));
    }

    /** Writes only what lies inside the circle of the given radius around the column (cx, cz). */
    int applyInside(int cx, int cz, int radius) {
        return apply(key -> inCircle(key, cx, cz, radius));
    }

    static boolean inCircle(long key, int cx, int cz, int radius) {
        return inCircle(BlockPos.getX(key) - cx, BlockPos.getZ(key) - cz, radius);
    }

    static boolean inCircle(int dx, int dz, int radius) {
        return (long) dx * dx + (long) dz * dz <= (long) radius * radius;
    }

    private int apply(LongPredicate filter) {
        int changed = 0;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (long key : cuts) {
            if (filter.test(key) && !blocks.containsKey(key) && write(BlockPos.of(key), air)) {
                changed++;
            }
        }
        for (Map.Entry<Long, BlockState> entry : blocks.entrySet()) {
            if (filter.test(entry.getKey()) && write(BlockPos.of(entry.getKey()), entry.getValue())) {
                changed++;
            }
        }
        return changed;
    }

    private boolean write(BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) == state) {
            return false;
        }
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        return true;
    }
}
