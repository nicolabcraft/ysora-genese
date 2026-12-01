package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class ModTags {
    /** Entities that need a biosphere (stage 3) to spawn naturally in the overworld. */
    public static final TagKey<EntityType<?>> NEEDS_BIOSPHERE = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "needs_biosphere"));

    private ModTags() {
    }
}
