package fr.galacticscience.gscore.engine;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The Stellar Engine core, master of the multiblock. There is one per planet, in the overworld, once the planet has
 * reached the required stage. It takes the items of the next ring by right click, pipes or cables.
 */
public class StellarEngineCoreBlock extends BaseEntityBlock {
    public static final MapCodec<StellarEngineCoreBlock> CODEC = simpleCodec(StellarEngineCoreBlock::new);

    public StellarEngineCoreBlock(Properties properties) {
        super(properties);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StellarEngineCoreBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.STELLAR_ENGINE_CORE.get(),
                (tickLevel, pos, tickState, engine) -> engine.serverTick((ServerLevel) tickLevel));
    }

    /** A core that got there without going through the item (commands, structures) is checked right after. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 1);
        }
    }

    /** Registers the engine, or breaks it (with its drop) if the planet may not have it. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!EngineSite.claim(level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    /** Right click with items puts what the next ring still needs inside the engine. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof StellarEngineCoreBlockEntity engine) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(engine.getInventory(), stack.copy(), false);
            int inserted = stack.getCount() - rest.getCount();
            if (inserted > 0) {
                if (!player.hasInfiniteMaterials()) {
                    stack.shrink(inserted);
                }
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Right click with an empty hand shows the current ring, what is missing and the energy. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof StellarEngineCoreBlockEntity engine) {
            engine.describeStatus(serverLevel).forEach(player::sendSystemMessage);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof StellarEngineCoreBlockEntity engine ? engine.getSignal() : 0;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof StellarEngineCoreBlockEntity engine) {
            engine.dropContents(level, pos);
            level.updateNeighbourForOutputSignal(pos, this);
            // an engine the planet refused (a second one, too early) never ran: it must not stop the real one
            if (level instanceof ServerLevel serverLevel && EngineSite.isRegistered(serverLevel, pos)) {
                engine.shutDown(serverLevel);
                EngineSite.release(serverLevel, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
