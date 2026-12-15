package fr.galacticscience.gscore.suit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * The link between the oxygen tanks and the Ad Astra suit, called from {@code SpaceSuitOxygenMixin}. The suit spends its own
 * reserve first; once it is empty the tanks give the oxygen it asks for, so the player never notices the change. Only when
 * the suit and the tanks are all empty does Ad Astra see no oxygen, and the breath reserve of {@code BreathSystem} takes over.
 */
public final class SuitOxygen {
    /** True when the tanks of this entity still hold oxygen. */
    public static boolean hasReserve(Entity entity) {
        return entity instanceof Player player && SuitTanks.peek(player).units() > 0;
    }

    /** Takes up to {@code units} out of the tanks of the entity (server only). Returns what came out. */
    public static int drain(Entity entity, long units) {
        if (!(entity instanceof ServerPlayer player) || units <= 0 || !player.hasData(SuitRegistry.TANKS.get())) {
            return 0;
        }
        SuitTanks tanks = SuitTanks.of(player);
        int taken = tanks.take((int) Math.min(units, Integer.MAX_VALUE));
        if (taken > 0) {
            SuitTanks.save(player, tanks);
        }
        return taken;
    }

    private SuitOxygen() {
    }
}
