package fr.galacticscience.gscore.core;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import fr.galacticscience.gscore.menu.CoreMenu;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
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
 * The Genesis Core: it terraforms the planet once it has received what the next stage needs.
 * There is one per planet and it only stands in the overworld.
 */
public class GenesisCoreBlock extends BaseEntityBlock {
    public static final MapCodec<GenesisCoreBlock> CODEC = simpleCodec(GenesisCoreBlock::new);

    public GenesisCoreBlock(Properties properties) {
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
        return new GenesisCoreBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.GENESIS_CORE.get(),
                (tickLevel, pos, tickState, core) -> core.serverTick((ServerLevel) tickLevel));
    }

    /** A core that got there without going through the item (commands, structures) is checked right after. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 1);
        }
    }

    /** Registers the core, or breaks it (with its drop) if the planet may not have it. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!CoreSite.claim(level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    /** Right click with items puts what the core still needs inside it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof GenesisCoreBlockEntity core) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(core.getInventory(), stack.copy(), false);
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

    /** Right click opens the screen: stage, what is still missing, effects, and the hold. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof GenesisCoreBlockEntity core) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> new CoreMenu(id, inventory, core),
                    getName()), pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GenesisCoreBlockEntity core ? core.getSignal() : 0;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof GenesisCoreBlockEntity core) {
            core.dropContents(level, pos);
            level.updateNeighbourForOutputSignal(pos, this);
            if (level instanceof ServerLevel serverLevel) {
                CoreSite.release(serverLevel, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
