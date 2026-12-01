package fr.galacticscience.gscore.silence;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The altar in the middle of the arena. A right click with the offering (config {@code offeringItem}) starts the summoning of
 * the Heart of the Silence: ten seconds of scene, then the boss. One fight at a time.
 */
public class SilenceAltarBlock extends Block {
    public SilenceAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        Optional<Item> offering = level.isClientSide ? Optional.empty() : SilenceConfig.offering();
        if (!level.isClientSide && offering.isPresent() && stack.is(offering.get())) {
            MinecraftServer server = level.getServer();
            if (SilenceFight.isBusy(server)) {
                player.displayClientMessage(Component.translatable("message.gscore.silence.busy"), true);
            } else if (SilenceFight.startRitual(server)) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            Optional<Item> offering = SilenceConfig.offering();
            if (SilenceFight.isBusy(level.getServer())) {
                player.displayClientMessage(Component.translatable("message.gscore.silence.busy"), true);
            } else if (offering.isPresent()) {
                player.displayClientMessage(Component.translatable("message.gscore.silence.altar_offering",
                        offering.get().getDescription()), true);
            } else {
                player.displayClientMessage(Component.translatable("message.gscore.silence.altar_dormant"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
