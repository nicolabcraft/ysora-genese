package fr.galacticscience.gscore.silence;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.engine.EngineAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Arriving in the Silence by any means builds the arena if needed and grants the advancement. The fight takes its damage here too. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SilenceEvents {
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() != SilenceArena.DIMENSION || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel silence = player.server.getLevel(SilenceArena.DIMENSION);
        if (silence != null) {
            SilenceArena.ensureBuilt(silence);
        }
        EngineAdvancements.grantSilence(player);
    }

    /** The damage the Heart takes goes through its phase rules (a single blow never skips a phase). */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof SilenceHeart heart) {
            event.setNewDamage(heart.adjustDamage(event.getSource(), event.getNewDamage()));
        }
    }

    private SilenceEvents() {
    }
}
