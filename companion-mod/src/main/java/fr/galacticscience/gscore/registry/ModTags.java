package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Entities that need a biosphere (stage 3) to spawn naturally in the overworld. */
    public static final TagKey<EntityType<?>> NEEDS_BIOSPHERE = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "needs_biosphere"));

    /** Surface blocks that pylons turn into dry earth, then grass. */
    public static final TagKey<Block> TERRAFORMABLE = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "terraformable"));

    /** Ground the Crater Guardian draws strength from in phase 3. */
    public static final TagKey<Block> REGOLITH_GROUND = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "regolith_ground"));

    private ModTags() {
    }
}
