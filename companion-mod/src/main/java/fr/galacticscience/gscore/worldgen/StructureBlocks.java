package fr.galacticscience.gscore.worldgen;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Blocks that the structures of Ysora look up by name, so the mod still loads (and falls back on vanilla) when the pack that
 * provides them is not there: the clear glass of Connected Glass, the sliding doors and the lamps of Ad Astra.
 */
public final class StructureBlocks {
    private static final ResourceLocation CLEAR_GLASS = ResourceLocation.fromNamespaceAndPath("connectedglass", "clear_glass");
    private static final ResourceLocation CLEAR_GLASS_PANE = ResourceLocation.fromNamespaceAndPath("connectedglass", "clear_glass_pane");

    /** The glass of every structure of the pack: Connected Glass "clear glass" (borderless pane of a frameless look), vanilla glass without it. */
    public static BlockState glass() {
        return BuiltInRegistries.BLOCK.getOptional(CLEAR_GLASS).orElse(Blocks.GLASS).defaultBlockState();
    }

    /**
     * The clear glass in place of vanilla glass (and of a glass pane), the other states untouched: the templates are drawn with
     * vanilla glass and swapped when they are placed.
     */
    public static BlockState swapGlass(BlockState state) {
        if (state.is(Blocks.GLASS)) {
            return glass();
        }
        if (state.is(Blocks.GLASS_PANE)) {
            Block pane = BuiltInRegistries.BLOCK.getOptional(CLEAR_GLASS_PANE).orElse(null);
            if (pane != null) {
                BlockState swapped = pane.defaultBlockState();
                for (Property<?> property : state.getProperties()) {
                    swapped = copy(state, swapped, property);
                }
                return swapped;
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return to.hasProperty(property) ? to.setValue(property, from.getValue(property)) : to;
    }

    @Nullable
    public static Block adAstra(String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", path)).orElse(null);
    }

    public static BlockState with(BlockState state, String property, String value) {
        Property<?> found = state.getBlock().getStateDefinition().getProperty(property);
        return found == null ? state : withValue(state, found, value);
    }

    private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(parsed -> state.setValue(property, parsed)).orElse(state);
    }

    /**
     * A sliding door of Ad Astra, 3 x 3, across a doorway: {@code controller} is the bottom middle block, the parts go to its left and
     * right and above (the offsets of {@code SlidingDoorPartProperty}), {@code facing} is where the door looks (outwards). Closed, it
     * seals. Nothing is placed when Ad Astra has no such door.
     */
    public static void slidingDoor(LevelAccessor level, String doorName, BlockPos controller, Direction facing) {
        slidingDoor(level, doorName, controller, facing, null);
    }

    /** Same, but only the cells inside {@code clip} are written (a piece draws its part of the door, chunk by chunk). */
    public static void slidingDoor(LevelAccessor level, String doorName, BlockPos controller, Direction facing, @Nullable BoundingBox clip) {
        Block door = adAstra(doorName);
        if (door == null) {
            return;
        }
        Direction side = facing.getClockWise().getOpposite();
        String[][] parts = {{"top_left", "top", "top_right"}, {"left", "center", "right"}, {"bottom_left", "bottom", "bottom_right"}};
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                BlockPos pos = controller.relative(side, column - 1).above(2 - row);
                if (clip != null && !clip.isInside(pos)) {
                    continue;
                }
                BlockState state = with(with(door.defaultBlockState(), "facing", facing.getName()), "part", parts[row][column]);
                level.setBlock(pos, state, 2);
            }
        }
    }

    private StructureBlocks() {
    }
}
