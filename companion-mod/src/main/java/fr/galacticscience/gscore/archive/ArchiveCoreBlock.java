package fr.galacticscience.gscore.archive;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The paving stone at the middle of a ruin that keeps the state of its trial (see {@link ArchiveCoreBlockEntity}). */
public class ArchiveCoreBlock extends BaseEntityBlock {
    public static final MapCodec<ArchiveCoreBlock> CODEC = simpleCodec(ArchiveCoreBlock::new);

    public ArchiveCoreBlock(Properties properties) {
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
        return new ArchiveCoreBlockEntity(pos, state);
    }

    /** The stone only hints at how far the trial went. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ArchiveCoreBlockEntity core) {
            String key = core.isSolved() ? "message.gscore.core_stone.solved" : "message.gscore.core_stone.progress";
            player.displayClientMessage(Component.translatable(key, core.getProgress(), ArchiveCoreBlockEntity.GLYPHS), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
