package fr.galacticscience.gscore.engine;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A block of a ring of the Stellar Engine. The engine lights it while its ring works. */
public class StellarRingBlock extends Block {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public StellarRingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }
}
