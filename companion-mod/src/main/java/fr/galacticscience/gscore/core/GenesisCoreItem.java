package fr.galacticscience.gscore.core;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;

/** Refuses to place a second Genesis Core, or one outside the overworld, and tells the player why. */
public class GenesisCoreItem extends BlockItem {
    public GenesisCoreItem(GenesisCoreBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            CoreSite.Refusal refusal = CoreSite.refusal(level, context.getClickedPos());
            if (refusal != null) {
                Player player = context.getPlayer();
                if (player != null) {
                    player.displayClientMessage(message(level, refusal), true);
                }
                return InteractionResult.FAIL;
            }
        }
        return super.place(context);
    }

    private static Component message(ServerLevel level, CoreSite.Refusal refusal) {
        if (refusal == CoreSite.Refusal.NOT_OVERWORLD) {
            return Component.translatable("message.gscore.core.only_overworld");
        }
        // ALREADY_PLACED means a registered core exists, so the lookup cannot come back empty
        BlockPos existing = CoreSite.existing(level.getServer()).pos();
        return Component.translatable("message.gscore.core.already_placed",
                existing.getX(), existing.getY(), existing.getZ());
    }
}
