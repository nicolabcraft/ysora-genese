package fr.galacticscience.gscore.gate;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The shimmering surface inside an open gate. It has no collision: an entity that stays inside for a
 * second is carried through by the vanilla portal machinery, which also handles the cooldown.
 */
public class GatePortalBlock extends Block implements Portal {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private static final VoxelShape SHAPE_X = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape SHAPE_Z = Block.box(6, 0, 0, 10, 16, 16);
    private static final int TRANSITION_TICKS = 20;

    public GatePortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !entity.canUsePortal(false)) {
            return;
        }
        if (!(entity instanceof Player) && !GateConfig.TELEPORT_ENTITIES.get()) {
            return;
        }
        VoxelShape shape = state.getShape(level, pos);
        if (Shapes.joinIsNotEmpty(Shapes.create(entity.getBoundingBox().move(-pos.getX(), -pos.getY(), -pos.getZ())),
                shape, BooleanOp.AND)) {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        // like the vanilla portals: players wait a moment, everything else goes at once (items touch the
        // portal only every few ticks, so a longer delay would never complete)
        return entity instanceof Player ? TRANSITION_TICKS : 0;
    }

    @Nullable
    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(this)) {
            return null;
        }
        Optional<GateControllerBlockEntity> controller = findController(level, pos, state.getValue(AXIS));
        if (controller.isEmpty()) {
            // a portal whose gate is gone or shut: it must not stay behind
            level.removeBlock(pos, false);
            return null;
        }
        return GateTeleporter.destination(level, controller.get(), entity);
    }

    /** The open controller this interior block belongs to, if any of the 12 candidate positions holds one. */
    public static Optional<GateControllerBlockEntity> findController(Level level, BlockPos pos, Direction.Axis axis) {
        for (int up = 1; up < GateGeometry.HEIGHT - 1; up++) {
            for (int along = -GateGeometry.HALF_WIDTH + 1; along <= GateGeometry.HALF_WIDTH - 1; along++) {
                BlockPos candidate = GateGeometry.at(pos, axis, -along, -up);
                if (level.getBlockEntity(candidate) instanceof GateControllerBlockEntity controller
                        && controller.isActive() && controller.getAxis() == axis) {
                    return Optional.of(controller);
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT,
                    SoundSource.BLOCKS, 0.5F, random.nextFloat() * 0.4F + 0.8F, false);
        }
        boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + (alongX ? random.nextDouble() : 0.5 + (random.nextDouble() - 0.5) * 0.2);
            double z = pos.getZ() + (alongX ? 0.5 + (random.nextDouble() - 0.5) * 0.2 : random.nextDouble());
            double y = pos.getY() + random.nextDouble();
            level.addParticle(ParticleTypes.PORTAL, x, y, z, (random.nextDouble() - 0.5) * 0.3, random.nextDouble() * 0.3,
                    (random.nextDouble() - 0.5) * 0.3);
        }
    }
}
