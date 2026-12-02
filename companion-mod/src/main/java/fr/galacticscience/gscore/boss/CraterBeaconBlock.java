package fr.galacticscience.gscore.boss;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Crater Beacon. A right click, from stage 3, in the overworld, under the open sky and with a free
 * arena around it, starts a countdown with sound and light. When it ends the beacon is used up and the
 * Crater Guardian rises. Anything missing is listed in chat and nothing is spent.
 */
public class CraterBeaconBlock extends BaseEntityBlock {
    public static final MapCodec<CraterBeaconBlock> CODEC = simpleCodec(CraterBeaconBlock::new);
    public static final BooleanProperty CHARGING = BooleanProperty.create("charging");

    /** The model is a base with a claw and a crystal, narrower than a cube. */
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 15, 14);

    public CraterBeaconBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraterBeaconBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.CRATER_BEACON.get(),
                (tickLevel, pos, tickState, beacon) -> beacon.serverTick((ServerLevel) tickLevel));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (state.getValue(CHARGING)) {
            player.sendSystemMessage(Component.translatable("message.gscore.beacon.charging"));
            return InteractionResult.CONSUME;
        }
        List<Component> problems = GuardianArena.problems(serverLevel, pos);
        if (!problems.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.gscore.beacon.missing_header"));
            problems.forEach(line -> player.sendSystemMessage(Component.literal("- ").append(line)));
            return InteractionResult.CONSUME;
        }
        if (level.getBlockEntity(pos) instanceof CraterBeaconBlockEntity beacon) {
            beacon.start();
            level.setBlock(pos, state.setValue(CHARGING, true), 3);
            GuardianArena.tell(serverLevel, pos, Component.translatable("message.gscore.beacon.warning", GuardianConfig.WARNING_SECONDS.get()));
        }
        return InteractionResult.CONSUME;
    }
}
