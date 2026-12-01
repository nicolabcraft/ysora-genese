package fr.galacticscience.gscore.terraform;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Turns the surface block of a column into earth, and sometimes plants something on it. */
final class SurfaceConversion {
    private static final int BIOSPHERE_STAGE = 3;
    private static final float COARSE_DIRT_SHARE = 0.7F;

    private static final float MEADOW_FLOWER = 0.05F;
    private static final float MEADOW_GRASS = 0.25F;
    private static final float FOREST_SAPLING = 0.03F;
    private static final float FOREST_GRASS = 0.15F;

    private static final List<Block> FLOWERS = List.of(Blocks.DANDELION, Blocks.POPPY, Blocks.AZURE_BLUET,
            Blocks.OXEYE_DAISY, Blocks.CORNFLOWER);
    private static final List<Block> SAPLINGS = List.of(Blocks.OAK_SAPLING, Blocks.OAK_SAPLING, Blocks.BIRCH_SAPLING);

    /**
     * Stages 1 and 2: regolith becomes coarse dirt or dirt. From stage 3 every terraformable block becomes grass.
     * Anything that is not in the tag {@code gscore:terraformable} is left alone.
     *
     * @return true if the block was replaced
     */
    static boolean convert(ServerLevel level, BlockPos pos, BlockState current, int stage, RandomSource random) {
        if (!current.is(ModTags.TERRAFORMABLE)) {
            return false;
        }
        BlockState result;
        if (stage >= BIOSPHERE_STAGE) {
            result = Blocks.GRASS_BLOCK.defaultBlockState();
        } else if (current.is(Blocks.DIRT) || current.is(Blocks.COARSE_DIRT)) {
            return false;
        } else {
            result = (random.nextFloat() < COARSE_DIRT_SHARE ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState();
        }
        level.setBlock(pos, result, Block.UPDATE_ALL);
        return true;
    }

    /** Short grass and flowers in the meadow, a few saplings in the forest. Only on grass with free air above. */
    static void plant(ServerLevel level, BlockPos surface, boolean forest, RandomSource random) {
        BlockPos above = surface.above();
        if (!level.getBlockState(surface).is(Blocks.GRASS_BLOCK) || !level.getBlockState(above).isAir()) {
            return;
        }
        Block plant = forest ? forestPlant(random) : meadowPlant(random);
        if (plant != null && plant.defaultBlockState().canSurvive(level, above)) {
            level.setBlock(above, plant.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    @Nullable
    private static Block meadowPlant(RandomSource random) {
        float roll = random.nextFloat();
        if (roll < MEADOW_FLOWER) {
            return FLOWERS.get(random.nextInt(FLOWERS.size()));
        }
        return roll < MEADOW_FLOWER + MEADOW_GRASS ? Blocks.SHORT_GRASS : null;
    }

    @Nullable
    private static Block forestPlant(RandomSource random) {
        float roll = random.nextFloat();
        if (roll < FOREST_SAPLING) {
            return SAPLINGS.get(random.nextInt(SAPLINGS.size()));
        }
        return roll < FOREST_SAPLING + FOREST_GRASS ? Blocks.SHORT_GRASS : null;
    }

    private SurfaceConversion() {
    }
}
