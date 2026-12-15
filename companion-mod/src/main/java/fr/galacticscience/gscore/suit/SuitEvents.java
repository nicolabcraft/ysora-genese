package fr.galacticscience.gscore.suit;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * What happens to the tanks worn in the space equipment page when the player dies: with {@code keepInventory} they come back
 * with him (the attachment is copied to the new body, see {@link SuitRegistry#TANKS}), without it they drop where he died like
 * the rest of his inventory and the attachment is emptied, so there is nothing left to copy.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SuitEvents {
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || keepsInventory(player)
                || !player.hasData(SuitRegistry.TANKS.get())) {
            return;
        }
        SuitTanks tanks = SuitTanks.of(player);
        for (ItemStack stack : tanks.stacks()) {
            if (!stack.isEmpty()) {
                ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack.copy());
                drop.setDefaultPickUpDelay();
                event.getDrops().add(drop);
            }
        }
        player.removeData(SuitRegistry.TANKS.get());
    }

    private static boolean keepsInventory(ServerPlayer player) {
        return player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
    }

    private SuitEvents() {
    }
}
