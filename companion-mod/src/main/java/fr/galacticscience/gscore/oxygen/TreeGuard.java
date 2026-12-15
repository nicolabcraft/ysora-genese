package fr.galacticscience.gscore.oxygen;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.advancement.HumorAdvancements;
import fr.galacticscience.gscore.vesta.VestaVoice;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Warns a player who starts cutting a tree that feeds an Oxygen Collector (the first oak of the dome, or any tree planted next to a
 * collector): cutting it starves the base of air (issue #2). The first log broken is refused, VESTA speaks and a red message
 * explains why; a second blow within {@link #CONFIRM_SECONDS} goes through. The warning comes back after that delay.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class TreeGuard {
    /** Seconds during which a second blow on a guarded log counts as a confirmation. */
    private static final int CONFIRM_SECONDS = 120;

    private static final Map<UUID, Long> CONFIRMED_UNTIL = new HashMap<>();

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()) {
            return;
        }
        if (!event.getState().is(BlockTags.LOGS) || !(event.getLevel() instanceof Level level)) {
            return;
        }
        BlockPos pos = event.getPos();
        if (!feedsCollector(level, pos)) {
            return;
        }
        long now = level.getGameTime();
        Long until = CONFIRMED_UNTIL.get(player.getUUID());
        if (until != null && now <= until) {
            // the warning was heard and the blow comes anyway: VESTA will remember it (advancement of the humor tab)
            HumorAdvancements.grant(player, HumorAdvancements.TREE);
            return;
        }
        CONFIRMED_UNTIL.put(player.getUUID(), now + CONFIRM_SECONDS * 20L);
        event.setCanceled(true);
        VestaVoice.say(player, "tree_warning");
        player.sendSystemMessage(Component.translatable("message.gscore.tree_warning").withStyle(ChatFormatting.RED));
    }

    /** True when an Oxygen Collector sees leaves of this tree: a collector within its radius (plus a margin for the crown). */
    private static boolean feedsCollector(Level level, BlockPos log) {
        int r = OxygenConfig.COLLECTOR_RADIUS.get() + 2;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    cursor.set(log.getX() + dx, log.getY() + dy, log.getZ() + dz);
                    if (level.isLoaded(cursor) && level.getBlockState(cursor).is(OxygenRegistry.OXYGEN_COLLECTOR.get())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CONFIRMED_UNTIL.remove(event.getEntity().getUUID());
    }

    private TreeGuard() {
    }
}
