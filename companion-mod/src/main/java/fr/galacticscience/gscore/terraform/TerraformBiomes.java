package fr.galacticscience.gscore.terraform;

import java.util.Optional;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;

/** The biomes pylons write, and which one a column gets at a given stage. */
public final class TerraformBiomes {
    public static final ResourceKey<Biome> STEPPE = key("terraformed_steppe");
    public static final ResourceKey<Biome> MEADOW = key("terraformed_meadow");
    public static final ResourceKey<Biome> FOREST = key("terraformed_forest");

    private static final int BIOSPHERE_STAGE = 3;

    /**
     * Biome a column must have. Below stage 3 it is the steppe. From stage 3 it is the meadow, and a column
     * already in the meadow may age into forest. The current biome is the only memory of a column, so
     * columns done at an earlier stage are redone on the next visit.
     */
    public static ResourceKey<Biome> target(int stage, Optional<ResourceKey<Biome>> current, RandomSource random) {
        if (stage < BIOSPHERE_STAGE) {
            return STEPPE;
        }
        if (current.filter(FOREST::equals).isPresent()) {
            return FOREST;
        }
        boolean ages = current.filter(MEADOW::equals).isPresent() && random.nextDouble() < GsConfig.FOREST_PROMOTION_CHANCE.get();
        return ages ? FOREST : MEADOW;
    }

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, path));
    }

    private TerraformBiomes() {
    }
}
