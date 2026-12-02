package fr.galacticscience.gscore.oxygen;

import org.jetbrains.annotations.Nullable;

import earth.terrarium.adastra.api.events.AdAstraEvents;
import fr.galacticscience.gscore.api.GenesisApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Who breathes in the overworld of Ysora. Ad Astra declares the overworld airless (datapack override of its planet
 * {@code earth}), so the bubbles of oxygen distributors and the space suits are the base. On top of that:
 * <ul>
 * <li>from the stage {@code stageTerraformed} the air is breathable in the biomes {@code gscore:terraformed_*};</li>
 * <li>from the stage {@code stageEverywhere} it is breathable everywhere;</li>
 * <li>wildlife (anything that is not a player, a villager, a pet, a leashed animal or a farm animal) is adapted and
 * always breathes.</li>
 * </ul>
 */
public final class OxygenRules {
    /** Entity types that are always farm animals, whatever the way they came to the world (Modern Chickens). */
    private static final String LIVESTOCK_NAMESPACE = "chickens";
    public static final TagKey<EntityType<?>> LIVESTOCK = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("gscore", "livestock"));

    /** Hooks the entity rule into Ad Astra. Called once at setup. */
    public static void register() {
        AdAstraEvents.EntityOxygenEvent.register(OxygenRules::entityBreathes);
    }

    /** True when the stage alone makes the whole overworld breathable. */
    public static boolean airEverywhere(@Nullable Level level) {
        return level != null && level.dimension() == Level.OVERWORLD
                && GenesisApi.getStageUnsafe() >= OxygenConfig.AIR_STAGE_EVERYWHERE.get();
    }

    /** True when the stage makes the air breathable at this block (everywhere, or in a terraformed biome). */
    public static boolean airAt(@Nullable Level level, BlockPos pos) {
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return false;
        }
        int stage = GenesisApi.getStageUnsafe();
        if (stage >= OxygenConfig.AIR_STAGE_EVERYWHERE.get()) {
            return true;
        }
        return stage >= OxygenConfig.AIR_STAGE_TERRAFORMED.get() && isTerraformed(level, pos);
    }

    public static boolean isTerraformed(Level level, BlockPos pos) {
        return level.getBiome(pos).unwrapKey()
                .map(key -> key.location().getNamespace().equals("gscore") && key.location().getPath().startsWith("terraformed_"))
                .orElse(false);
    }

    /** Listener of {@code EntityOxygenEvent}: {@code adAstraSays} is what Ad Astra decided (bubble, planet). */
    private static boolean entityBreathes(Entity entity, boolean adAstraSays) {
        if (adAstraSays) {
            return true;
        }
        Level level = entity.level();
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        if (!followsPlayerRule(entity)) {
            return true;
        }
        return airAt(level, BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ()));
    }

    /**
     * True for the creatures that need real air: players, villagers, tamed animals, leashed animals, farm animals (bred on
     * a farm or of a livestock type) and any animal that was not born in the wild.
     */
    public static boolean followsPlayerRule(Entity entity) {
        if (entity instanceof Player || !OxygenConfig.WILDLIFE_ADAPTED.get()) {
            return true;
        }
        if (entity instanceof AbstractVillager
                || entity instanceof TamableAnimal pet && pet.isTame()
                || entity instanceof AbstractHorse horse && horse.isTamed()
                || entity instanceof Mob mob && mob.isLeashed()
                || isLivestockType(entity.getType())) {
            return true;
        }
        if (entity instanceof Animal) {
            int origin = entity.getData(OxygenAttachments.ORIGIN.get());
            return origin != OxygenAttachments.WILD;
        }
        return false;
    }

    private static boolean isLivestockType(EntityType<?> type) {
        return type.is(LIVESTOCK) || BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(LIVESTOCK_NAMESPACE);
    }

    private OxygenRules() {
    }
}
