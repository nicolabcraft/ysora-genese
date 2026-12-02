package fr.galacticscience.gscore.silence;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One of the four stellar lanterns of the arena of the Silence, on top of a pillar. Phase 1 of the fight keeps them out
 * until players light them again, see {@link SilenceHeart}. The block itself only carries its state.
 */
public class StellarLanternBlock extends Block {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    /** The model is a lantern cage on a foot, narrower than a cube. */
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    public StellarLanternBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }
}
