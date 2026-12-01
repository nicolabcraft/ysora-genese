package fr.galacticscience.gscore.gate;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

/**
 * Controller of a gate, set in the middle of the bottom row of the frame. A right click with an
 * attunement item opens the gate, an empty hand shows its state, sneaking with an empty hand closes it.
 */
public class GateControllerBlock extends BaseEntityBlock {
    public static final MapCodec<GateControllerBlock> CODEC = simpleCodec(GateControllerBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public GateControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GateControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.GATE_CONTROLLER.get(),
                (tickLevel, pos, tickState, gate) -> gate.serverTick((ServerLevel) tickLevel));
    }

    /** Right click with an attunement item: tries to open the gate towards its destination. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        GateDestination destination = GateDestination.fromItem(stack);
        if (destination == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof GateControllerBlockEntity gate) {
            Component refusal = gate.activate(serverLevel, destination, player, stack);
            if (refusal != null) {
                player.sendSystemMessage(refusal);
            } else {
                player.sendSystemMessage(Component.translatable("message.gscore.gate.opened",
                        GateDestination.dimensionName(destination.dimension())));
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof GateControllerBlockEntity gate) {
            if (player.isShiftKeyDown() && gate.isActive() && !gate.isReturnGate()) {
                gate.close(serverLevel, true);
                player.sendSystemMessage(Component.translatable("message.gscore.gate.closed"));
            } else {
                gate.describeStatus(serverLevel).forEach(player::sendSystemMessage);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            if (level.getBlockEntity(pos) instanceof GateControllerBlockEntity gate) {
                gate.close(serverLevel, false);
            }
            GateData.get(serverLevel.getServer()).removeReturnGate(serverLevel.dimension(), pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
