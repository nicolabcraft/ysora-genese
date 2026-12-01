package fr.galacticscience.gscore.silence;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The altar in the middle of the arena. The boss of the Silence is summoned from here (a later milestone); until then it
 * only answers with a message.
 */
public class SilenceAltarBlock extends Block {
    public SilenceAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.gscore.silence.altar_dormant"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
