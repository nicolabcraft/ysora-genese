package fr.galacticscience.gscore.archive;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The terminal of a vault: it replays an Echo, a recording left by the Architects. The text depends on where the terminal
 * stands, so two ruins rarely say the same thing. Texts are translation keys {@code echo.gscore.0} to {@code echo.gscore.N-1}.
 */
public class ArchiveTerminalBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ArchiveTerminalBlock> CODEC = simpleCodec(ArchiveTerminalBlock::new);
    /** Number of Echo texts in the lang files. */
    public static final int ECHO_COUNT = 9;

    public ArchiveTerminalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** The number of the Echo this terminal plays. */
    public static int echoOf(BlockPos pos) {
        return Math.floorMod((int) ((pos.asLong() * 0x9E3779B97F4A7C15L) >>> 33), ECHO_COUNT);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            int echo = echoOf(pos);
            player.sendSystemMessage(Component.translatable("message.gscore.terminal.header").withStyle(ChatFormatting.AQUA));
            player.sendSystemMessage(Component.translatable("echo.gscore." + echo).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
            serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 0.7F);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                    10, 0.3, 0.2, 0.3, 0.02);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
