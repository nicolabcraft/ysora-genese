package fr.galacticscience.gscore.gate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shape of a gate: a vertical frame 5 wide and 6 high, the controller in the middle of the bottom row,
 * an empty interior of 3 by 4. A position is described by {@code along} (-2 to 2, sideways from the
 * controller) and {@code up} (0 to 5, above the controller).
 */
public final class GateGeometry {
    public static final int HALF_WIDTH = 2;
    public static final int HEIGHT = 6;

    public static BlockPos at(BlockPos controller, Direction.Axis axis, int along, int up) {
        return axis == Direction.Axis.X ? controller.offset(along, up, 0) : controller.offset(0, up, along);
    }

    /** Direction a player walks to go through a gate whose frame runs along {@code axis}. */
    public static Direction normal(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
    }

    private static boolean isFrameCell(int along, int up) {
        return up == 0 || up == HEIGHT - 1 || Math.abs(along) == HALF_WIDTH;
    }

    /** The 17 positions that must hold a gate frame block (the controller is the 18th cell). */
    public static List<BlockPos> frame(BlockPos controller, Direction.Axis axis) {
        List<BlockPos> cells = new ArrayList<>();
        for (int up = 0; up < HEIGHT; up++) {
            for (int along = -HALF_WIDTH; along <= HALF_WIDTH; along++) {
                if (isFrameCell(along, up) && !(along == 0 && up == 0)) {
                    cells.add(at(controller, axis, along, up));
                }
            }
        }
        return cells;
    }

    /** The 12 positions inside the frame. */
    public static List<BlockPos> interior(BlockPos controller, Direction.Axis axis) {
        List<BlockPos> cells = new ArrayList<>();
        for (int up = 1; up < HEIGHT - 1; up++) {
            for (int along = -HALF_WIDTH + 1; along <= HALF_WIDTH - 1; along++) {
                cells.add(at(controller, axis, along, up));
            }
        }
        return cells;
    }

    public static boolean frameComplete(BlockGetter level, BlockPos controller, Direction.Axis axis) {
        for (BlockPos pos : frame(controller, axis)) {
            if (!level.getBlockState(pos).is(ModBlocks.GATE_FRAME.get())) {
                return false;
            }
        }
        return true;
    }

    /** The orientation in which the frame around this controller is complete, X first. */
    public static Optional<Direction.Axis> findAxis(BlockGetter level, BlockPos controller) {
        if (frameComplete(level, controller, Direction.Axis.X)) {
            return Optional.of(Direction.Axis.X);
        }
        if (frameComplete(level, controller, Direction.Axis.Z)) {
            return Optional.of(Direction.Axis.Z);
        }
        return Optional.empty();
    }

    /** Air, a replaceable plant or snow layer, or the gate's own portal: nothing in the way. */
    public static boolean isClear(BlockState state) {
        return state.isAir() || state.is(ModBlocks.GATE_PORTAL.get())
                || (state.canBeReplaced() && state.getFluidState().isEmpty());
    }

    public static boolean interiorClear(BlockGetter level, BlockPos controller, Direction.Axis axis) {
        for (BlockPos pos : interior(controller, axis)) {
            if (!isClear(level.getBlockState(pos))) {
                return false;
            }
        }
        return true;
    }

    private GateGeometry() {
    }
}
