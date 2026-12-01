package fr.galacticscience.gscore.effect;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.registry.ModTags;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Below stage 3 animals of the tag {@code gscore:needs_biosphere} do not appear on their own in the
 * overworld, neither through natural spawning nor with the world generation. Spawn eggs and spawners still work.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SpawnRestriction {
    private static final int BIOSPHERE_STAGE = 3;

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.CHUNK_GENERATION) {
            return;
        }
        if (event.getLevel().getLevel().dimension() != Level.OVERWORLD
                || !event.getEntity().getType().is(ModTags.NEEDS_BIOSPHERE)) {
            return;
        }
        if (GsConfig.NO_ANIMALS_BEFORE_BIOSPHERE.get() && GenesisApi.getStageUnsafe() < BIOSPHERE_STAGE) {
            event.setSpawnCancelled(true);
        }
    }

    private SpawnRestriction() {
    }
}
