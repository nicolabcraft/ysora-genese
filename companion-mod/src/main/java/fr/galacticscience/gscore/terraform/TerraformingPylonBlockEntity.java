package fr.galacticscience.gscore.terraform;

import java.util.List;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.core.GenesisEnergy;
import fr.galacticscience.gscore.engine.StellarEngine;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rewrites the world around itself. Each operation picks a random column inside its current radius
 * and terraforms it. The radius grows with the operations, up to the maximum of the planet stage.
 */
public class TerraformingPylonBlockEntity extends BlockEntity {
    public static final int MAX_SIGNAL = 15;

    private static final int START_RADIUS = 3;
    private static final int SIGNAL_INTERVAL = 20;
    private static final String ENERGY_KEY = "energy";
    private static final String RADIUS_KEY = "radius";
    private static final String OPERATIONS_KEY = "operations";

    private final GenesisEnergy energy = new GenesisEnergy(GsConfig.PYLON_ENERGY_CAPACITY::get, this::setChanged);

    private int radius = START_RADIUS;
    /** Operations done since the radius last grew. */
    private int operations;
    private int signal;

    public TerraformingPylonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TERRAFORMING_PYLON.get(), pos, state);
    }

    public GenesisEnergy getEnergy() {
        return energy;
    }

    public int getSignal() {
        return signal;
    }

    public void serverTick(ServerLevel level) {
        long time = level.getGameTime();
        if (time % StellarEngine.pylonInterval(GsConfig.PYLON_OPERATION_INTERVAL_TICKS.get()) == 0) {
            operate(level);
        }
        if (time % SIGNAL_INTERVAL == 0) {
            refreshSignal(level);
        }
    }

    private void operate(ServerLevel level) {
        int stage = GenesisApi.getStage(level.getServer());
        int cost = StellarEngine.pylonCost(GsConfig.PYLON_ENERGY_PER_OPERATION.get());
        if (GsConfig.pylonMaxRadius(stage) == 0 || energy.getEnergyStored() < cost) {
            return;
        }
        // uniform over the disc: the distance goes with the square root of a uniform draw
        double distance = currentRadius(stage) * Math.sqrt(level.random.nextDouble());
        double angle = level.random.nextDouble() * Math.PI * 2;
        int x = worldPosition.getX() + (int) Math.round(distance * Math.cos(angle));
        int z = worldPosition.getZ() + (int) Math.round(distance * Math.sin(angle));

        ColumnTerraformer.Outcome outcome = ColumnTerraformer.terraform(level, x, z, stage, level.random);
        if (outcome == ColumnTerraformer.Outcome.SKIPPED) {
            return;
        }
        if (outcome == ColumnTerraformer.Outcome.CHANGED) {
            energy.consume(cost);
        }
        operations++;
        if (operations >= GsConfig.PYLON_OPERATIONS_PER_RADIUS.get()) {
            operations = 0;
            radius = Math.min(radius + 1, GsConfig.pylonMaxRadius(stage));
        }
        setChanged();
    }

    /** The grown radius, held back by the maximum of the stage (which a config change may have lowered). */
    private int currentRadius(int stage) {
        return Math.min(radius, GsConfig.pylonMaxRadius(stage));
    }

    private void refreshSignal(ServerLevel level) {
        int updated = computeSignal(GenesisApi.getStage(level.getServer()));
        if (updated != signal) {
            signal = updated;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    /** Comparator output: current radius over maximum radius, 0 while the pylon sleeps. */
    private int computeSignal(int stage) {
        int max = GsConfig.pylonMaxRadius(stage);
        return max == 0 ? 0 : Mth.ceil((double) MAX_SIGNAL * currentRadius(stage) / max);
    }

    public List<Component> describeStatus(ServerLevel level) {
        return PylonStatus.describe(GenesisApi.getStage(level.getServer()), radius, energy.getEnergyStored());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(ENERGY_KEY, energy.rawStored());
        tag.putInt(RADIUS_KEY, radius);
        tag.putInt(OPERATIONS_KEY, operations);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.setRawStored(tag.getInt(ENERGY_KEY));
        radius = Math.max(START_RADIUS, tag.getInt(RADIUS_KEY));
        operations = Math.max(0, tag.getInt(OPERATIONS_KEY));
    }
}
