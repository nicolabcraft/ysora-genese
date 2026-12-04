package fr.galacticscience.gscore.oxygen;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The alarm lamp of a base: a beacon on a plate that sits on any face of a block. It watches the air zone of the room it stands in (the room of
 * an Oxygen Distributor, see {@link AirZones}) and, while that zone is in alert, lights up in red (air leak, oxygen out) or in amber
 * (oxygen low) and alternates between bright and dim, giving real light. The server drives it (see {@link AlarmLampBlockEntity});
 * the client only draws the states of the block ({@link #MODE}, {@link #LIT}) and tints the light of the room while the player stands
 * in the alert (see {@code AlarmLight}). Idle, the lamp is a dark lens and gives no light.
 */
public class AlarmLampBlock extends BaseEntityBlock {
    public static final MapCodec<AlarmLampBlock> CODEC = simpleCodec(AlarmLampBlock::new);
    /** The side the lens points to: the lamp stands on the opposite side. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);
    /** The bright half of the pulse. Always false while idle. */
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public enum Mode implements StringRepresentable {
        IDLE("idle"), LOW("low"), ALERT("alert");

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        /** The mode that goes with an alert of the zone. */
        public static Mode of(AirZones.Alert alert) {
            return switch (alert) {
                case NONE -> IDLE;
                case LOW -> LOW;
                case LEAK, OUT -> ALERT;
            };
        }

        /** The level of {@link AlarmPulse} of the mode (0 idle, 1 low, 2 the red alert). */
        public int level() {
            return switch (this) {
                case IDLE -> 0;
                case LOW -> 1;
                case ALERT -> 2;
            };
        }
    }

    private static final VoxelShape UP = Block.box(3, 0, 3, 13, 11, 13);
    private static final VoxelShape DOWN = Block.box(3, 5, 3, 13, 16, 13);
    private static final VoxelShape NORTH = Block.box(3, 3, 5, 13, 13, 16);
    private static final VoxelShape SOUTH = Block.box(3, 3, 0, 13, 13, 11);
    private static final VoxelShape WEST = Block.box(5, 3, 3, 16, 13, 13);
    private static final VoxelShape EAST = Block.box(0, 3, 3, 11, 13, 13);

    public AlarmLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(MODE, Mode.IDLE).setValue(LIT, false));
    }

    /** Block light of a state: nothing idle, 15 in the bright half of a red pulse and 13 of an amber one, 3 in the dim half. */
    public static int light(BlockState state) {
        Mode mode = state.getValue(MODE);
        if (mode == Mode.IDLE) {
            return 0;
        }
        boolean lit = state.getValue(LIT);
        return mode == Mode.ALERT ? (lit ? 15 : 3) : (lit ? 13 : 3);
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
        builder.add(FACING, MODE, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> DOWN;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> UP;
        };
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** The lamp needs something to stand on: a block with a shape behind it (glass and ribs count, air does not). */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos support = pos.relative(state.getValue(FACING).getOpposite());
        return !level.getBlockState(support).getCollisionShape(level, support).isEmpty();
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
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlarmLampBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, OxygenRegistry.ALARM_LAMP_BE.get(),
                (tickLevel, pos, tickState, lamp) -> lamp.serverTick((ServerLevel) tickLevel, pos, tickState));
    }
}
