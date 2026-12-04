package fr.galacticscience.gscore.oxygen;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The oxygen screen: a flat display that hangs on a wall and shows the air of the room it looks at, the room of an Oxygen
 * Distributor (see {@link AirZones}): the oxygen left in the distributor's tank as a percentage and a gauge, green while all is well,
 * amber when it runs low, red and flashing for an air leak or when the oxygen is out. Like the {@link AlarmLampBlock} it needs no
 * player nearby and no wire: the server reads the zones ({@link OxygenScreenBlockEntity}) and the client draws the numbers (see
 * {@code OxygenScreenRenderer}); the block model is only the dark case with its brass rim and its empty glass.
 */
public class OxygenScreenBlock extends BaseEntityBlock {
    public static final MapCodec<OxygenScreenBlock> CODEC = simpleCodec(OxygenScreenBlock::new);
    /** The side the glass looks to: the screen hangs on the wall behind it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape NORTH = Block.box(0.5, 2, 12, 15.5, 14, 16);
    private static final VoxelShape SOUTH = Block.box(0.5, 2, 0, 15.5, 14, 4);
    private static final VoxelShape WEST = Block.box(12, 2, 0.5, 16, 14, 15.5);
    private static final VoxelShape EAST = Block.box(0, 2, 0.5, 4, 14, 15.5);

    public OxygenScreenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    /**
     * The screen looks away from the wall it is put on. Aimed at the floor or the ceiling it takes the wall the player looks at,
     * or else any wall next to the spot.
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        if (clicked.getAxis().isHorizontal()) {
            BlockState state = defaultBlockState().setValue(FACING, clicked);
            return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
        }
        Direction look = context.getHorizontalDirection().getOpposite();
        for (Direction side : new Direction[] {look, look.getClockWise(), look.getCounterClockWise(), look.getOpposite()}) {
            BlockState state = defaultBlockState().setValue(FACING, side);
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                return state;
            }
        }
        return null;
    }

    /** The wall behind must be solid on the side the screen hangs on. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction wall = state.getValue(FACING).getOpposite();
        BlockPos support = pos.relative(wall);
        return level.getBlockState(support).isFaceSturdy(level, support, state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OxygenScreenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, OxygenRegistry.OXYGEN_SCREEN_BE.get(),
                (tickLevel, pos, tickState, screen) -> screen.serverTick((ServerLevel) tickLevel, pos));
    }
}
