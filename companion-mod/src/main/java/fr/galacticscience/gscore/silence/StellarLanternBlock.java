package fr.galacticscience.gscore.silence;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * One of the four stellar lanterns of the arena of the Silence, on top of a pillar. Phase 1 of the fight keeps them out
 * until players light them again, see {@link SilenceHeart}. The block itself only carries its state.
 */
public class StellarLanternBlock extends Block {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public StellarLanternBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }
}
