package fr.galacticscience.gscore.wreck;

import java.util.ArrayList;
import java.util.List;
import earth.terrarium.adastra.common.blocks.SlidingDoorBlock;
import earth.terrarium.adastra.common.blocks.properties.SlidingDoorPartProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The two Ad Astra sliding doors of the airlock of the emergency module, for the test commands. The doors are the player's:
 * nothing closes them, and leaving both open lets the air of the dome leak into the crater (the strict rule of the guide).
 */
public final class AirlockDoors {
    /** How far from the spawn cell of the dome the doors are looked for (the outer one stands 11 blocks away). */
    private static final int SEARCH = 14;

    /** The controllers of the sliding doors met on a straight line from the spawn cell of the dome (the airlock axis). */
    public static List<BlockPos> find(ServerLevel level, BlockPos dome) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            List<BlockPos> found = new ArrayList<>();
            for (int step = 1; step <= SEARCH; step++) {
                BlockPos pos = dome.relative(direction, step);
                if (!level.isLoaded(pos)) {
                    return List.of();
                }
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof SlidingDoorBlock && state.getValue(SlidingDoorBlock.PART).isController()) {
                    found.add(pos);
                }
            }
            if (!found.isEmpty()) {
                return List.copyOf(found);
            }
        }
        return List.of();
    }

    /** Opens both doors of the airlock of the module, as a careless player would leave them (test command). Returns the doors opened. */
    public static int openAll(ServerLevel level, BlockPos dome) {
        int opened = 0;
        for (BlockPos door : find(level, dome)) {
            BlockState state = level.getBlockState(door);
            if (!state.getValue(SlidingDoorBlock.OPEN)) {
                setOpen(level, door, state, true);
                opened++;
            }
        }
        return opened;
    }

    /** Closes both doors again (test command). Returns the doors closed. */
    public static int closeAll(ServerLevel level, BlockPos dome) {
        int closed = 0;
        for (BlockPos door : find(level, dome)) {
            BlockState state = level.getBlockState(door);
            if (state.getValue(SlidingDoorBlock.OPEN)) {
                setOpen(level, door, state, false);
                closed++;
            }
        }
        return closed;
    }

    private static void setOpen(ServerLevel level, BlockPos door, BlockState state, boolean open) {
        Direction across = state.getValue(SlidingDoorBlock.FACING).getClockWise();
        for (SlidingDoorPartProperty part : SlidingDoorPartProperty.values()) {
            BlockPos partPos = door.relative(across, part.xOffset()).above(part.yOffset());
            BlockState partState = level.getBlockState(partPos);
            if (partState.getBlock() instanceof SlidingDoorBlock && partState.getValue(SlidingDoorBlock.OPEN) != open) {
                level.setBlockAndUpdate(partPos, partState.setValue(SlidingDoorBlock.OPEN, open));
            }
        }
    }

    private AirlockDoors() {
    }
}
