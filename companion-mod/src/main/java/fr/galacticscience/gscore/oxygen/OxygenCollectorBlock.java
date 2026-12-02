package fr.galacticscience.gscore.oxygen;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import fr.galacticscience.gscore.menu.CollectorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The Oxygen Collector: it breathes the leaves around it and pushes the oxygen into the machines next to it. */
public class OxygenCollectorBlock extends BaseEntityBlock {
    public static final MapCodec<OxygenCollectorBlock> CODEC = simpleCodec(OxygenCollectorBlock::new);

    public OxygenCollectorBlock(Properties properties) {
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
        return new OxygenCollectorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, OxygenRegistry.OXYGEN_COLLECTOR_BE.get(),
                (tickLevel, pos, tickState, collector) -> collector.serverTick((ServerLevel) tickLevel));
    }

    /** Right click: opens the screen (leaves seen, flow, energy and tank). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof OxygenCollectorBlockEntity collector) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> new CollectorMenu(id, inventory, collector),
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
        return level.getBlockEntity(pos) instanceof OxygenCollectorBlockEntity collector ? collector.getSignal() : 0;
    }
}
