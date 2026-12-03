package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.boss.CraterGuardian;
import fr.galacticscience.gscore.boss.RegolithBoulder;
import fr.galacticscience.gscore.civilization.VaultWarden;
import fr.galacticscience.gscore.silence.ShadowOrb;
import fr.galacticscience.gscore.silence.SilenceHeart;
import fr.galacticscience.gscore.silence.SilenceShadow;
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

    /** The final boss: a dark heart floating above the altar of the Silence. */
    public static final DeferredHolder<EntityType<?>, EntityType<SilenceHeart>> SILENCE_HEART =
            ENTITIES.register("silence_heart", () -> EntityType.Builder.of(SilenceHeart::new, MobCategory.MONSTER)
                    .sized(3.6F, 4.0F)
                    .fireImmune()
                    .clientTrackingRange(12)
                    .build("silence_heart"));

    public static final DeferredHolder<EntityType<?>, EntityType<ShadowOrb>> SHADOW_ORB =
            ENTITIES.register("shadow_orb", () -> EntityType.Builder.<ShadowOrb>of(ShadowOrb::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("shadow_orb"));

    /** A weakened copy of a player, summoned in phase 3. */
    public static final DeferredHolder<EntityType<?>, EntityType<SilenceShadow>> SILENCE_SHADOW =
            ENTITIES.register("silence_shadow", () -> EntityType.Builder.of(SilenceShadow::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(8)
                    .build("silence_shadow"));

    /** Boss of the sealed vaults of the Architects: a giant husk in armor. */
    public static final DeferredHolder<EntityType<?>, EntityType<VaultWarden>> VAULT_WARDEN =
            ENTITIES.register("vault_warden", () -> EntityType.Builder.of(VaultWarden::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.74F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("vault_warden"));

    private ModEntities() {
    }
}
