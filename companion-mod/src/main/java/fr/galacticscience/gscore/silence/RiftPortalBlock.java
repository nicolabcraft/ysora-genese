package fr.galacticscience.gscore.silence;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.engine.EngineConfig;
import fr.galacticscience.gscore.engine.EngineSite;
import fr.galacticscience.gscore.engine.EngineStructure;
import fr.galacticscience.gscore.engine.StellarEngine;
import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The surface of the Rift. Above the engine core it is a vertical column that leads to the Silence; inside the Silence it
 * fills the return arch and leads back to the engine. No collision: a player who stays inside for a second is carried
 * through by the vanilla portal machinery, which also handles the cooldown.
 */
public class RiftPortalBlock extends Block implements Portal {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    private static final VoxelShape SHAPE_X = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape SHAPE_Y = Block.box(3, 0, 3, 13, 16, 13);
    private static final VoxelShape SHAPE_Z = Block.box(6, 0, 0, 10, 16, 16);
    private static final int TRANSITION_TICKS = 20;

    public RiftPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
    }

    /** The state of the column above the engine core. */
    public static BlockState verticalState() {
        return ModBlocks.RIFT_PORTAL.get().defaultBlockState().setValue(AXIS, Direction.Axis.Y);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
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
        if (!(entity instanceof Player) && !EngineConfig.RIFT_TELEPORT_ENTITIES.get()) {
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
        // like the vanilla portals: players wait a moment, everything else goes at once
        return entity instanceof Player ? TRANSITION_TICKS : 0;
    }

    @Nullable
    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        MinecraftServer server = level.getServer();
        if (level.dimension() == SilenceArena.DIMENSION) {
            return towardsEngine(server, entity);
        }
        if (!StellarEngine.riftOpen()) {
            // a Rift that is not open any more (engine broken, ring lost) does not let anything through
            return null;
        }
        ServerLevel silence = server.getLevel(SilenceArena.DIMENSION);
        if (silence == null) {
            return null;
        }
        SilenceArena.ensureBuilt(silence);
        return new DimensionTransition(silence, Vec3.atBottomCenterOf(SilenceArena.arrivalPos()), Vec3.ZERO, 180.0F, 0.0F,
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** Back to the engine: two blocks beside its core, facing it. Without an engine, to the spawn of the planet. */
    private static DimensionTransition towardsEngine(MinecraftServer server, Entity entity) {
        ServerLevel overworld = server.overworld();
        GlobalPos engine = EngineSite.existing(server);
        BlockPos feet = engine != null ? EngineStructure.arrival(engine.pos())
                : entity.adjustSpawnLocation(overworld, overworld.getSharedSpawnPos());
        float yaw = engine != null ? 90.0F : entity.getYRot();
        return new DimensionTransition(overworld, Vec3.atBottomCenterOf(feet), Vec3.ZERO, yaw, 0.0F,
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT,
                    SoundSource.BLOCKS, 0.5F, random.nextFloat() * 0.3F + 0.5F, false);
        }
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
            double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
            double y = pos.getY() + random.nextDouble();
            level.addParticle(ParticleTypes.END_ROD, x, y, z, (random.nextDouble() - 0.5) * 0.04, 0.05 + random.nextDouble() * 0.05,
                    (random.nextDouble() - 0.5) * 0.04);
        }
    }
}
