package fr.galacticscience.gscore.oxygen;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Remembers where animals come from. Animals that appear on their own are wildlife (adapted to the air of Ysora);
 * the young born from breeding are farm animals and need breathable air like the player.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class OxygenEvents {
    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!(event.getEntity() instanceof Animal animal)) {
            return;
        }
        MobSpawnType type = event.getSpawnType();
        if (type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION || type == MobSpawnType.STRUCTURE
                || type == MobSpawnType.EVENT || type == MobSpawnType.SPAWNER || type == MobSpawnType.TRIAL_SPAWNER) {
            animal.setData(OxygenAttachments.ORIGIN.get(), OxygenAttachments.WILD);
        } else if (type == MobSpawnType.BREEDING) {
            animal.setData(OxygenAttachments.ORIGIN.get(), OxygenAttachments.BRED);
        }
    }

    @SubscribeEvent
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (event.getChild() != null) {
            event.getChild().setData(OxygenAttachments.ORIGIN.get(), OxygenAttachments.BRED);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OxygenCollectorBlockEntity.forgetAll();
    }

    private OxygenEvents() {
    }
}
