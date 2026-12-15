package fr.galacticscience.gscore.oxygen;

import org.jetbrains.annotations.Nullable;

import earth.terrarium.adastra.api.events.AdAstraEvents;
import earth.terrarium.adastra.api.systems.OxygenApi;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.civilization.EntrancePiece;
import fr.galacticscience.gscore.civilization.ShaftPiece;
import fr.galacticscience.gscore.colony.ColonyPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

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

    /**
     * How far (in blocks, along the six axes) a leaf looks for air. Ad Astra only looks at the six neighbours, so the inside of
     * a canopy (leaves under leaves) rots even in a working bubble: 4 to 12 leaves of a small oak, enough to starve an Oxygen
     * Collector that had just what it needed.
     */
    public static final int LEAF_SHELTER = 3;

    /** Structures whose inside is breathable air, whatever the stage of the planet. */
    public static final TagKey<Structure> BREATHABLE_STRUCTURES = TagKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath("ysora", "breathable"));
    /** Structures with a domed volume of air on the surface (the colonies): the air is the shape of the dome, at any height. */
    public static final TagKey<Structure> BREATHABLE_DOMES = TagKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath("ysora", "breathable_domes"));

    /** Hooks the entity rule and the leaf rule into Ad Astra. Called once at setup. */
    public static void register() {
        AdAstraEvents.EntityOxygenEvent.register(OxygenRules::entityBreathes);
        AdAstraEvents.EnvironmentTickEvent.register(OxygenRules::environmentTick);
    }

    /**
     * Listener of {@code EnvironmentTickEvent} (random tick of an airless planet, before Ad Astra destroys plants): false spares
     * the block. A leaf survives when air lies within {@link #LEAF_SHELTER} blocks of it, so a tree that stands in a bubble keeps
     * its whole canopy, and when an Oxygen Collector counts it among its leaves (see {@link OxygenCollectorBlockEntity#sees}): those are
     * the leaves a base breathes from, and they must outlive a bubble that goes out for a moment (the distributor starting up, a power
     * cut, a door left open), otherwise the base could not light its air again. Leaves out in the open still die.
     */
    private static boolean environmentTick(ServerLevel level, BlockPos pos, BlockState state, short temperature) {
        return !state.is(BlockTags.LEAVES) || !airNear(level, pos, LEAF_SHELTER) && !OxygenCollectorBlockEntity.sees(level, pos);
    }

    /** True when the block or a block up to {@code reach} away along one of the six axes has air (bubble or stage). */
    public static boolean airNear(Level level, BlockPos pos, int reach) {
        if (OxygenApi.API.hasOxygen(level, pos)) {
            return true;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Direction direction : Direction.values()) {
            for (int step = 1; step <= reach; step++) {
                if (OxygenApi.API.hasOxygen(level, cursor.setWithOffset(pos, direction.getStepX() * step,
                        direction.getStepY() * step, direction.getStepZ() * step))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** True when the stage alone makes the whole overworld breathable. */
    public static boolean airEverywhere(@Nullable Level level) {
        return level != null && level.dimension() == Level.OVERWORLD
                && GenesisApi.getStageUnsafe() >= OxygenConfig.AIR_STAGE_EVERYWHERE.get();
    }

    /** True when the stage makes the air breathable at this block (everywhere, in a terraformed biome, in a safe civilization or under a colony dome). */
    public static boolean airAt(@Nullable Level level, BlockPos pos) {
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return false;
        }
        if (inBreathableStructure(level, pos) || inDome(level, pos)) {
            return true;
        }
        int stage = GenesisApi.getStageUnsafe();
        if (stage >= OxygenConfig.AIR_STAGE_EVERYWHERE.get()) {
            return true;
        }
        return stage >= OxygenConfig.AIR_STAGE_TERRAFORMED.get() && isTerraformed(level, pos);
    }

    /**
     * True inside a structure of the tag {@code ysora:breathable} (the underground civilizations with air, see
     * {@code docs/monde/civilisations.md}): in the rooms, in the well of the spiral stair and in the sealed part of the entrance on
     * the surface (its two {@code air} markers), never in the open ground around them. The air belongs to the structure itself, not
     * to a machine: it never runs out and it does not depend on chunks being loaded together. Server side only (the client has no
     * structure data).
     */
    public static boolean inBreathableStructure(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        StructureStart start = server.structureManager().getStructureWithPieceAt(pos, BREATHABLE_STRUCTURES);
        if (!start.isValid()) {
            return false;
        }
        for (StructurePiece piece : start.getPieces()) {
            if (!piece.getBoundingBox().isInside(pos)) {
                continue;
            }
            if (piece instanceof ShaftPiece well) {
                if (well.hasAir(pos)) {
                    return true;
                }
            } else if (piece instanceof EntrancePiece entrance) {
                if (entrance.hasAir(pos)) {
                    return true;
                }
            } else {
                return true;
            }
        }
        return false;
    }

    /**
     * True under the dome of a colony (a piece of a structure of the tag {@code ysora:breathable_domes}): inside the hemisphere
     * and the airlock only, never in the open ground around it. Server side only, like {@link #inBreathableStructure}.
     */
    public static boolean inDome(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        StructureStart start = server.structureManager().getStructureWithPieceAt(pos, BREATHABLE_DOMES);
        if (!start.isValid()) {
            return false;
        }
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof ColonyPiece colony && colony.getBoundingBox().isInside(pos) && colony.hasAir(pos)) {
                return true;
            }
            if (piece instanceof fr.galacticscience.gscore.village.VillagePiece village && village.getBoundingBox().isInside(pos) && village.hasAir(pos)) {
                return true;
            }
        }
        return false;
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
