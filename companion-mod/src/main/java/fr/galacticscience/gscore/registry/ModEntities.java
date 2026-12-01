package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.boss.CraterGuardian;
import fr.galacticscience.gscore.boss.RegolithBoulder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, GsCore.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<CraterGuardian>> CRATER_GUARDIAN =
            ENTITIES.register("crater_guardian", () -> EntityType.Builder.of(CraterGuardian::new, MobCategory.MONSTER)
                    .sized(2.0F, 3.0F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("crater_guardian"));

    public static final DeferredHolder<EntityType<?>, EntityType<RegolithBoulder>> REGOLITH_BOULDER =
            ENTITIES.register("regolith_boulder", () -> EntityType.Builder.<RegolithBoulder>of(RegolithBoulder::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("regolith_boulder"));

    private ModEntities() {
    }
}
